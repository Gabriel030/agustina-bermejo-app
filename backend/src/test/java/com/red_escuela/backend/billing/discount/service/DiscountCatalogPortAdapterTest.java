package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.billing.discount.DiscountDraftBuilder;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionStatus;
import com.red_escuela.backend.billing.discount.repository.DiscountDefinitionRepository;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.pricing.domain.PriceVersionResolution;
import com.red_escuela.backend.billing.pricing.service.PriceReader;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.module.DiscountBudgetCategory;
import com.red_escuela.backend.shared.module.DiscountCatalogItem;
import com.red_escuela.backend.shared.module.DiscountOfferKind;
import com.red_escuela.backend.shared.module.DiscountCostEstimate;
import com.red_escuela.backend.shared.module.DiscountCostQuery;
import com.red_escuela.backend.shared.module.DiscountDefinitionKind;
import com.red_escuela.backend.shared.module.DiscountDefinitionSummary;
import com.red_escuela.backend.shared.module.DiscountTerms;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Tag("D-240")
@Tag("D-073")
class DiscountCatalogPortAdapterTest {
    private static final LocalDate TODAY = LocalDate.of(2031, 3, 10);
    private static final NonNegativeMoney PRICE = NonNegativeMoney.of(new BigDecimal("100000.00"), Currency.ARS);

    private final DiscountDefinitionRepository repository = mock(DiscountDefinitionRepository.class);
    private final PriceReader priceReader = mock(PriceReader.class);
    private final Clock clock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private final DiscountCatalogPortAdapter adapter = new DiscountCatalogPortAdapter(repository, priceReader, clock);

    private static DiscountDefinition definitionOf(long id, DiscountDraftBuilder builder) {
        DiscountDefinition definition = DiscountDefinition.publishDiscountDefinition(builder.build(), 1L, Instant.parse("2031-03-01T10:00:00Z"));
        ReflectionTestUtils.setField(definition, "id", id);
        return definition;
    }

    private void priceInForce() {
        PriceVersionResolution resolution = new PriceVersionResolution(9L, PRICE, NonNegativeMoney.of(BigDecimal.ZERO, Currency.ARS), PRICE);
        when(priceReader.findPriceVersionEffectiveOn(any(), any(), any())).thenReturn(Optional.of(resolution));
    }

    @Test
    void listingInstallmentsReturnsAvailableScholarshipsAsGrantableAndSkipsOtherCategories() {
        when(repository.findCatalog(null, DiscountDefinitionStatus.ACTIVE)).thenReturn(List.of(
                definitionOf(1L, DiscountDraftBuilder.scholarship().named("Beca general").withPercent("30")),
                definitionOf(2L, DiscountDraftBuilder.annualUpfront().withPercent("10"))));

        List<DiscountCatalogItem> items = adapter.listAvailable(DiscountBudgetCategory.INSTALLMENTS);

        assertThat(items).hasSize(1);
        DiscountCatalogItem item = items.get(0);
        assertThat(item.discountDefinitionId()).isEqualTo(1L);
        assertThat(item.name()).isEqualTo("Beca general");
        assertThat(item.category()).isEqualTo(DiscountBudgetCategory.INSTALLMENTS);
        assertThat(item.grantable()).isTrue();
        assertThat(item.kind()).contains(DiscountOfferKind.SCHOLARSHIP);
        assertThat(item.terms().orElseThrow().percentage().orElseThrow()).isEqualTo(Percentage.ofPoints(new BigDecimal("30")));
    }

    @Test
    void listingRetentionReturnsTheScholarshipsAndFullPaymentReturnsTheAnnualUpfrontOnes() {
        DiscountDefinition scholarship = definitionOf(1L, DiscountDraftBuilder.scholarship());
        DiscountDefinition annual = definitionOf(2L, DiscountDraftBuilder.annualUpfront().withPercent("10"));
        when(repository.findCatalog(null, DiscountDefinitionStatus.ACTIVE)).thenReturn(List.of(scholarship, annual));

        assertThat(adapter.listAvailable(DiscountBudgetCategory.RETENTION)).extracting(DiscountCatalogItem::discountDefinitionId).containsExactly(1L);
        List<DiscountCatalogItem> fullPayment = adapter.listAvailable(DiscountBudgetCategory.FULL_PAYMENT);
        assertThat(fullPayment).extracting(DiscountCatalogItem::discountDefinitionId).containsExactly(2L);
        assertThat(fullPayment.get(0).grantable()).isFalse();
    }

    @Test
    void listingSkipsDefinitionsThatAreNotYetAvailableOrAlreadyExpired() {
        when(repository.findCatalog(null, DiscountDefinitionStatus.ACTIVE)).thenReturn(List.of(
                definitionOf(1L, DiscountDraftBuilder.scholarship().availableFrom(TODAY.plusDays(1))),
                definitionOf(2L, DiscountDraftBuilder.scholarship().availableFrom(TODAY.minusDays(30)).availableUntil(TODAY.minusDays(1))),
                definitionOf(3L, DiscountDraftBuilder.scholarship().availableFrom(TODAY.minusDays(30)))));

        assertThat(adapter.listAvailable(DiscountBudgetCategory.INSTALLMENTS)).extracting(DiscountCatalogItem::discountDefinitionId).containsExactly(3L);
    }

    @Test
    void aPromotionWithItsOwnInstallmentsEstimatesTheSavingTimesTheInstallments() {
        DiscountDefinition definition = definitionOf(5L, DiscountDraftBuilder.cohortPromotion().forProgram(4L).withPercent("10").withInstallments(3));
        when(repository.findById(5L)).thenReturn(Optional.of(definition));
        priceInForce();

        DiscountCostEstimate estimate = adapter.estimateCost(new DiscountCostQuery(5L, OfferingReference.ofProgram(4L), Optional.empty(), 0));

        verify(priceReader).findPriceVersionEffectiveOn(OfferingReference.ofProgram(4L), FeeType.MONTHLY_INSTALLMENT, TODAY);
        assertThat(estimate.status()).isEqualTo(DiscountCostEstimate.Status.ESTIMATED);
        assertThat(estimate.cost().orElseThrow()).isEqualTo(Money.of(new BigDecimal("30000.00"), Currency.ARS));
    }

    @Test
    void aScholarshipWithoutCalculationUsesTheOfferedTermsAndTheCoveredInstallments() {
        when(repository.findById(6L)).thenReturn(Optional.of(definitionOf(6L, DiscountDraftBuilder.scholarship())));
        priceInForce();

        DiscountCostEstimate estimate = adapter.estimateCost(new DiscountCostQuery(6L, OfferingReference.ofProgram(4L),
                Optional.of(DiscountTerms.ofPercentage(Percentage.ofPoints(new BigDecimal("20")))), 4));

        assertThat(estimate.status()).isEqualTo(DiscountCostEstimate.Status.ESTIMATED);
        assertThat(estimate.cost().orElseThrow().amount()).isEqualByComparingTo("80000.00");
    }

    @Test
    void aFixedAmountScholarshipIsCappedByThePriceOfTheLine() {
        when(repository.findById(6L)).thenReturn(Optional.of(definitionOf(6L, DiscountDraftBuilder.scholarship())));
        priceInForce();

        DiscountCostEstimate estimate = adapter.estimateCost(new DiscountCostQuery(6L, OfferingReference.ofProgram(4L),
                Optional.of(DiscountTerms.ofAmount(Money.of(new BigDecimal("150000.00"), Currency.ARS))), 2));

        assertThat(estimate.cost().orElseThrow().amount()).isEqualByComparingTo("200000.00");
    }

    @Test
    void aScholarshipWithoutTermsOrWithoutCoveredInstallmentsIsNotApplicableAndNeverAsksForAPrice() {
        when(repository.findById(6L)).thenReturn(Optional.of(definitionOf(6L, DiscountDraftBuilder.scholarship())));

        DiscountCostEstimate withoutTerms = adapter.estimateCost(new DiscountCostQuery(6L, OfferingReference.ofProgram(4L), Optional.empty(), 4));
        DiscountCostEstimate withoutInstallments = adapter.estimateCost(new DiscountCostQuery(6L, OfferingReference.ofProgram(4L),
                Optional.of(DiscountTerms.ofPercentage(Percentage.ofPoints(new BigDecimal("20")))), 0));

        assertThat(withoutTerms.status()).isEqualTo(DiscountCostEstimate.Status.NOT_APPLICABLE);
        assertThat(withoutInstallments.status()).isEqualTo(DiscountCostEstimate.Status.NOT_APPLICABLE);
        verifyNoInteractions(priceReader);
    }

    @Test
    void anOfferingOutsideTheDefinitionScopeIsNotApplicable() {
        when(repository.findById(5L)).thenReturn(Optional.of(definitionOf(5L, DiscountDraftBuilder.cohortPromotion().forProgram(4L).withPercent("10"))));

        DiscountCostEstimate estimate = adapter.estimateCost(new DiscountCostQuery(5L, OfferingReference.ofProgram(8L), Optional.empty(), 0));

        assertThat(estimate.status()).isEqualTo(DiscountCostEstimate.Status.NOT_APPLICABLE);
        verifyNoInteractions(priceReader);
    }

    @Test
    void anAnnualUpfrontDefinitionHasNoFeeToPriceAndIsNotApplicable() {
        when(repository.findById(7L)).thenReturn(Optional.of(definitionOf(7L, DiscountDraftBuilder.annualUpfront().withPercent("10"))));

        assertThat(adapter.estimateCost(new DiscountCostQuery(7L, OfferingReference.ofProgram(4L), Optional.empty(), 0)).status())
                .isEqualTo(DiscountCostEstimate.Status.NOT_APPLICABLE);
    }

    @Test
    void withoutAPriceInForceTheEstimateReportsNoEffectivePrice() {
        when(repository.findById(5L)).thenReturn(Optional.of(definitionOf(5L, DiscountDraftBuilder.cohortPromotion().forProgram(4L).withPercent("10"))));
        when(priceReader.findPriceVersionEffectiveOn(any(), any(), any())).thenReturn(Optional.empty());

        assertThat(adapter.estimateCost(new DiscountCostQuery(5L, OfferingReference.ofProgram(4L), Optional.empty(), 0)).status())
                .isEqualTo(DiscountCostEstimate.Status.NO_EFFECTIVE_PRICE);
    }

    @Test
    void anUnknownDefinitionReportsDefinitionNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        DiscountCostEstimate estimate = adapter.estimateCost(new DiscountCostQuery(99L, OfferingReference.ofProgram(4L), Optional.empty(), 0));

        assertThat(estimate.status()).isEqualTo(DiscountCostEstimate.Status.DEFINITION_NOT_FOUND);
        assertThat(estimate.cost()).isEmpty();
    }

    @Test
    void findingAnExistingDefinitionReturnsItsKindWindowAndNotArchived() {
        LocalDate from = LocalDate.of(2031, 4, 1);
        LocalDate to = LocalDate.of(2031, 6, 30);
        when(repository.findById(5L)).thenReturn(Optional.of(definitionOf(5L,
                DiscountDraftBuilder.cohortPromotion().named("Promo").withPercent("10").withEnrollmentWindow(from, to))));

        DiscountDefinitionSummary summary = adapter.findDefinition(5L).orElseThrow();

        assertThat(summary.discountDefinitionId()).isEqualTo(5L);
        assertThat(summary.name()).isEqualTo("Promo");
        assertThat(summary.kind()).isEqualTo(DiscountDefinitionKind.COHORT_PROMOTION);
        assertThat(summary.archived()).isFalse();
        assertThat(summary.enrollmentWindowFrom()).contains(from);
        assertThat(summary.enrollmentWindowTo()).contains(to);
    }

    @Test
    void findingAClosedDefinitionReportsItArchived() {
        DiscountDefinition definition = definitionOf(6L, DiscountDraftBuilder.scholarship());
        ReflectionTestUtils.setField(definition, "status", DiscountDefinitionStatus.CLOSED);
        when(repository.findById(6L)).thenReturn(Optional.of(definition));

        assertThat(adapter.findDefinition(6L).orElseThrow().archived()).isTrue();
    }

    @Test
    void findingAnEarlyPaymentDefinitionReportsItsKind() {
        when(repository.findById(8L)).thenReturn(Optional.of(definitionOf(8L, DiscountDraftBuilder.earlyPayment().withPercent("5"))));

        assertThat(adapter.findDefinition(8L).orElseThrow().kind()).isEqualTo(DiscountDefinitionKind.EARLY_PAYMENT);
    }

    @Test
    void findingAMissingDefinitionReturnsEmpty() {
        when(repository.findById(7L)).thenReturn(Optional.empty());

        assertThat(adapter.findDefinition(7L)).isEmpty();
    }
}
