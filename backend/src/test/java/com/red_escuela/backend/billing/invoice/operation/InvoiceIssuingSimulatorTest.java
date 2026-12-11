package com.red_escuela.backend.billing.invoice.operation;

import com.red_escuela.backend.billing.invoice.domain.DiscountType;
import com.red_escuela.backend.billing.pricing.exception.NoEffectivePriceException;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.billing.invoice.domain.issuing.DiscountCandidateOrigin;
import com.red_escuela.backend.billing.invoice.domain.issuing.DiscountSimulationEntry;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceDiscountCandidate;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingContext;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingPreview;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingSimulation;
import com.red_escuela.backend.billing.invoice.policy.issuing.ChargeKeyNotAlreadyUsedPolicy;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.policy.PolicySet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.red_escuela.backend.billing.invoice.operation.IssuingTestData.ars;
import static com.red_escuela.backend.billing.invoice.operation.IssuingTestData.candidate;
import static com.red_escuela.backend.billing.invoice.operation.IssuingTestData.withOrigin;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("D-129")
@Tag("D-295")
@Tag("D-323")
@Tag("D-547")
class InvoiceIssuingSimulatorTest {

    private static final InvoiceType MONTHLY = InvoiceType.MONTHLY_INSTALLMENT;

    private final InvoiceIssuingContextLoader contextLoader = mock(InvoiceIssuingContextLoader.class);
    private final InvoiceDiscountCandidateStrategy cohortEntry = mock(InvoiceDiscountCandidateStrategy.class);
    private final InvoiceDiscountCandidateStrategy studentDiscount = mock(InvoiceDiscountCandidateStrategy.class);
    private final InvoiceDiscountCalculator calculator = new InvoiceDiscountCalculator(new InvoiceIssuingOperationConfiguration().invoiceDiscountSelectionPolicySet());

    private InvoiceDiscountSelector selector() {
        when(cohortEntry.origin()).thenReturn(DiscountCandidateOrigin.COHORT_ENTRY);
        when(studentDiscount.origin()).thenReturn(DiscountCandidateOrigin.STUDENT_DISCOUNT);
        return new InvoiceDiscountSelector(List.of(cohortEntry, studentDiscount), calculator);
    }

    private InvoiceIssuingSimulator simulator(PolicySet<InvoiceIssuingContext> policies) {
        return new InvoiceIssuingSimulator(contextLoader, policies, selector(), calculator);
    }

    private InvoiceIssuingContext contextWithCandidates(List<InvoiceDiscountCandidate> candidates, Long existingInvoiceId) {
        InvoiceIssuingContext context = IssuingTestData.context(IssuingTestData.monthly(), Currency.ARS, existingInvoiceId, null);
        when(contextLoader.loadContextLockingRecipient(context.request())).thenReturn(context);
        when(cohortEntry.findDiscountCandidatesForInvoice(context)).thenReturn(List.of());
        when(studentDiscount.findDiscountCandidatesForInvoice(context)).thenReturn(candidates);
        return context;
    }

    private InvoiceIssuingSimulation.InvoiceWouldBeIssued simulate(List<InvoiceDiscountCandidate> candidates) {
        InvoiceIssuingContext context = contextWithCandidates(candidates, null);
        return (InvoiceIssuingSimulation.InvoiceWouldBeIssued) simulator(PolicySet.of(List.of())).simulateInvoiceIssuing(context.request());
    }

    @Test
    void theBestSavingWinsAndTheOtherDiscountIsDiscardedBecauseAnotherIsMoreFavorable() {
        InvoiceDiscountCandidate scholarship = candidate(DiscountType.SCHOLARSHIP, 1, MONTHLY, "100.00", "30.00");
        InvoiceDiscountCandidate promotion = candidate(DiscountType.COHORT_PROMOTION, 2, MONTHLY, "100.00", "8.00");

        InvoiceIssuingSimulation.InvoiceWouldBeIssued result = simulate(List.of(promotion, scholarship));

        assertThat(result.discounts()).extracting(DiscountSimulationEntry::candidate, DiscountSimulationEntry::winner, DiscountSimulationEntry::discardCode)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(scholarship, true, null),
                        org.assertj.core.groups.Tuple.tuple(promotion, false, "DISCOUNT_OUTBID_BY_A_BETTER_ONE"));
        assertThat(result.total()).isEqualTo(ars("70.00"));
    }

    @Test
    void anEqualSavingGoesToTheScholarshipAndTheCohortPromotionIsDiscarded() {
        InvoiceDiscountCandidate cohort = candidate(DiscountType.COHORT_PROMOTION, 1, MONTHLY, "100.00", "10.00");
        InvoiceDiscountCandidate scholarship = candidate(DiscountType.SCHOLARSHIP, 2, MONTHLY, "100.00", "10.00");

        InvoiceIssuingSimulation.InvoiceWouldBeIssued result = simulate(List.of(cohort, scholarship));

        assertThat(result.discounts()).filteredOn(DiscountSimulationEntry::winner).extracting(DiscountSimulationEntry::candidate).containsExactly(scholarship);
        assertThat(result.discounts()).filteredOn(entry -> !entry.winner()).extracting(DiscountSimulationEntry::candidate).containsExactly(cohort);
    }

    @Test
    void aDiscountOfAnotherInvoiceTypeIsDiscardedBecauseItDoesNotApplyToThisInvoiceType() {
        InvoiceDiscountCandidate annual = candidate(DiscountType.ANNUAL_UPFRONT, 1, InvoiceType.ANNUAL_UPFRONT, "100.00", "40.00");
        InvoiceDiscountCandidate scholarship = candidate(DiscountType.SCHOLARSHIP, 2, MONTHLY, "100.00", "10.00");

        InvoiceIssuingSimulation.InvoiceWouldBeIssued result = simulate(List.of(annual, scholarship));

        assertThat(result.discounts()).filteredOn(entry -> entry.candidate() == annual).extracting(DiscountSimulationEntry::discardCode)
                .containsExactly("DISCOUNT_NOT_APPLICABLE_TO_INVOICE_TYPE");
        assertThat(result.total()).isEqualTo(ars("90.00"));
    }

    @Test
    void aChargeWithoutAnEffectivePriceIsReportedAsPricelessInsteadOfFailing() {
        InvoiceIssuingContext context = IssuingTestData.context(IssuingTestData.monthly(), Currency.ARS, null, null);
        when(contextLoader.loadContextLockingRecipient(context.request())).thenThrow(new NoEffectivePriceException(FeeType.MONTHLY_INSTALLMENT, java.time.LocalDate.of(2026, 4, 1)));

        InvoiceIssuingSimulation result = simulator(PolicySet.of(List.of())).simulateInvoiceIssuing(context.request());

        assertThat(result).isInstanceOf(InvoiceIssuingSimulation.InvoiceWouldHaveNoPrice.class);
    }

    @Test
    void withoutCandidatesTheTotalIsThePriceAndNoDiscountIsListed() {
        InvoiceIssuingSimulation.InvoiceWouldBeIssued result = simulate(List.of());

        assertThat(result.discounts()).isEmpty();
        assertThat(result.listPrice()).isEqualTo(ars("100.00"));
        assertThat(result.marketingDiscount()).isEqualTo(ars("0.00"));
        assertThat(result.total()).isEqualTo(ars("100.00"));
    }

    @Test
    void theSimulatedTotalEqualsTheTotalThatTheIssuancePreviewReports() {
        InvoiceDiscountCandidate scholarship = candidate(DiscountType.SCHOLARSHIP, 1, MONTHLY, "100.00", "30.00");
        InvoiceDiscountCandidate promotion = candidate(DiscountType.COHORT_PROMOTION, 2, MONTHLY, "100.00", "8.00");
        InvoiceIssuingContext context = contextWithCandidates(List.of(promotion, scholarship), null);
        PolicySet<InvoiceIssuingContext> policies = PolicySet.of(List.of());
        InvoiceDiscountSelector selector = selector();

        InvoiceIssuingSimulation.InvoiceWouldBeIssued simulated = (InvoiceIssuingSimulation.InvoiceWouldBeIssued)
                new InvoiceIssuingSimulator(contextLoader, policies, selector, calculator).simulateInvoiceIssuing(context.request());
        InvoiceIssuingPreview.InvoiceWouldBeIssued previewed = (InvoiceIssuingPreview.InvoiceWouldBeIssued)
                new InvoiceIssuingPreviewer(contextLoader, policies, selector).previewInvoiceIssuing(context.request());

        assertThat(simulated.total()).isEqualTo(previewed.total());
    }

    @Test
    void theSimulationNeverRegistersNorConsumesAnyDiscount() {
        InvoiceDiscountCandidate scholarship = candidate(DiscountType.SCHOLARSHIP, 1, MONTHLY, "100.00", "30.00");
        InvoiceIssuingContext context = contextWithCandidates(List.of(withOrigin(scholarship, DiscountCandidateOrigin.STUDENT_DISCOUNT)), null);

        simulator(PolicySet.of(List.of())).simulateInvoiceIssuing(context.request());

        verify(studentDiscount, never()).registerWinnerBeforeInvoiceIsAssembled(any(), any());
        verify(studentDiscount, never()).markDiscountAsApplied(any());
        verify(studentDiscount, never()).findDiscountCandidatesUnderEnrollmentLock(any());
    }

    @Test
    void aChargeAlreadyIssuedIsReportedWithItsInvoiceAndWithoutDiscounts() {
        InvoiceIssuingContext context = contextWithCandidates(List.of(), 77L);

        InvoiceIssuingSimulation result = simulator(PolicySet.of(List.of(new ChargeKeyNotAlreadyUsedPolicy()))).simulateInvoiceIssuing(context.request());

        assertThat(result).isEqualTo(new InvoiceIssuingSimulation.InvoiceWouldBeAlreadyIssued(77L));
    }
}
