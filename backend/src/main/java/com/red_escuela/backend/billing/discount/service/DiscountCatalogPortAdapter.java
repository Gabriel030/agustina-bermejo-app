package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.billing.discount.domain.DiscountBudgetCategories;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionAvailability;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionStatus;
import com.red_escuela.backend.billing.discount.domain.DiscountSavingCalculator;
import com.red_escuela.backend.billing.discount.repository.DiscountDefinitionRepository;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.billing.pricing.domain.PriceVersionResolution;
import com.red_escuela.backend.billing.pricing.service.PriceReader;
import com.red_escuela.backend.shared.domain.MonetaryAdjustment;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.module.DiscountBudgetCategory;
import com.red_escuela.backend.shared.module.DiscountCatalogItem;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountCostEstimate;
import com.red_escuela.backend.shared.module.DiscountCostQuery;
import com.red_escuela.backend.shared.module.DiscountDefinitionKind;
import com.red_escuela.backend.shared.module.DiscountDefinitionSummary;
import com.red_escuela.backend.shared.module.DiscountTerms;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class DiscountCatalogPortAdapter implements DiscountCatalogPort {
    private final DiscountDefinitionRepository repository;
    private final PriceReader priceReader;
    private final Clock clock;

    public DiscountCatalogPortAdapter(DiscountDefinitionRepository repository, PriceReader priceReader, Clock clock) {
        this.repository = repository;
        this.priceReader = priceReader;
        this.clock = clock;
    }

    @Override
    public List<DiscountCatalogItem> listAvailable(DiscountBudgetCategory category) {
        LocalDate today = LocalDate.now(clock);
        return repository.findCatalog(null, DiscountDefinitionStatus.ACTIVE).stream()
                .filter(definition -> definition.availabilityOn(today) == DiscountDefinitionAvailability.AVAILABLE)
                .filter(definition -> DiscountBudgetCategories.of(definition).contains(category))
                .map(definition -> toItem(definition, category))
                .toList();
    }

    @Override
    public DiscountCostEstimate estimateCost(DiscountCostQuery query) {
        Optional<DiscountDefinition> found = repository.findById(query.discountDefinitionId());
        if (found.isEmpty()) {
            return DiscountCostEstimate.withoutCost(DiscountCostEstimate.Status.DEFINITION_NOT_FOUND);
        }
        DiscountDefinition definition = found.get();
        Optional<MonetaryAdjustment> calculation = query.terms().map(DiscountTermsTranslator::toAdjustment).or(() -> Optional.ofNullable(definition.getCalculation()));
        Optional<FeeType> feeType = definition.findPricedFeeType();
        int uses = usesOf(definition, query);
        boolean inScope = definition.findPricedOffering().map(query.offering()::equals).orElse(true);
        if (calculation.isEmpty() || feeType.isEmpty() || uses < 1 || !inScope) {
            return DiscountCostEstimate.withoutCost(DiscountCostEstimate.Status.NOT_APPLICABLE);
        }
        Optional<NonNegativeMoney> price = priceReader.findPriceVersionEffectiveOn(query.offering(), feeType.get(), LocalDate.now(clock)).map(PriceVersionResolution::finalAmount);
        if (price.isEmpty()) {
            return DiscountCostEstimate.withoutCost(DiscountCostEstimate.Status.NO_EFFECTIVE_PRICE);
        }
        NonNegativeMoney saving = DiscountSavingCalculator.calculateSavingOnFinalPrice(calculation.get(), price.get(), Optional.ofNullable(definition.getCapPerInvoice()));
        return DiscountCostEstimate.estimated(saving.value().multipliedBy(uses));
    }

    @Override
    public Optional<DiscountDefinitionSummary> findDefinition(Long discountDefinitionId) {
        return repository.findById(discountDefinitionId).map(DiscountCatalogPortAdapter::toSummary);
    }

    private static DiscountDefinitionSummary toSummary(DiscountDefinition definition) {
        DiscountDefinitionKind kind = DiscountDefinitionKind.valueOf(definition.getDiscountType().name());
        boolean archived = definition.getStatus() == DiscountDefinitionStatus.CLOSED;
        return new DiscountDefinitionSummary(definition.getId(), definition.getName(), kind, archived,
                Optional.ofNullable(definition.getEnrollmentWindowFrom()), Optional.ofNullable(definition.getEnrollmentWindowTo()));
    }

    private static int usesOf(DiscountDefinition definition, DiscountCostQuery query) {
        if (definition.getApplicableInvoiceType() != InvoiceType.MONTHLY_INSTALLMENT) {
            return 1;
        }
        return definition.getInstallmentsTotal() != null ? definition.getInstallmentsTotal() : query.coveredInstallments();
    }

    private static DiscountCatalogItem toItem(DiscountDefinition definition, DiscountBudgetCategory category) {
        return new DiscountCatalogItem(definition.getId(), definition.getName(), category, DiscountTermsTranslator.toTerms(definition.getCalculation()),
                definition.findPricedOffering(), definition.getDiscountType().offerKind());
    }
}
