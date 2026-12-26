package com.red_escuela.backend.crm.offer.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.offer.domain.BudgetCategoryTranslator;
import com.red_escuela.backend.crm.offer.domain.BudgetLineTranslator;
import com.red_escuela.backend.crm.offer.domain.InstallmentsInYear;
import com.red_escuela.backend.crm.offer.entity.DiscountOffer;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferTermsRequest;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferCostUnavailableException;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferNotEligibleException;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferScopeInvalidException;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferTermsInvalidException;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferTypeNotOfferableException;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.exception.BadRequestException;
import com.red_escuela.backend.shared.module.DiscountCatalogItem;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountCostEstimate;
import com.red_escuela.backend.shared.module.DiscountCostQuery;
import com.red_escuela.backend.shared.module.DiscountTerms;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class DiscountOfferEstimator {

    private final DiscountCatalogPort catalogPort;

    public DiscountOfferEstimator(DiscountCatalogPort catalogPort) {
        this.catalogPort = catalogPort;
    }

    public List<DiscountCatalogItem> catalog(DiscountBudgetCategory category) {
        return catalogPort.listAvailable(BudgetCategoryTranslator.toPort(category)).stream()
                .filter(DiscountCatalogItem::grantable).toList();
    }

    public DiscountOfferQuote quote(DiscountBudgetCategory category, Long discountDefinitionId, Long programId, Long courseId,
                                    DiscountOfferTermsRequest termsRequest, Integer coveredInstallments) {
        DiscountCatalogItem item = catalogPort.listAvailable(BudgetCategoryTranslator.toPort(category)).stream()
                .filter(candidate -> candidate.discountDefinitionId().equals(discountDefinitionId)).findFirst()
                .orElseThrow(DiscountOfferNotEligibleException::new);
        if (!item.grantable()) {
            throw new DiscountOfferTypeNotOfferableException();
        }
        OfferingReference offering = offeringOf(item, programId, courseId);
        Optional<DiscountTerms> terms = item.terms().isPresent() ? item.terms() : requestedTerms(termsRequest);
        if (terms.isEmpty()) {
            throw new DiscountOfferTermsInvalidException();
        }
        int installments = coveredInstallments == null ? 1 : coveredInstallments;
        DiscountCostEstimate estimate = catalogPort.estimateCost(new DiscountCostQuery(discountDefinitionId, offering, terms, installments));
        return switch (estimate.status()) {
            case ESTIMATED -> new DiscountOfferQuote(discountDefinitionId, item.name(), offering, terms, installments, estimate.cost().orElseThrow(),
                    BudgetLineTranslator.toBudgetLine(item.kind().orElseThrow()));
            case NO_EFFECTIVE_PRICE -> throw new DiscountOfferCostUnavailableException();
            case NOT_APPLICABLE, DEFINITION_NOT_FOUND -> throw new DiscountOfferNotEligibleException();
        };
    }

    public Money estimateCostForYearOf(DiscountOffer offer, LocalDate today) {
        int installmentsInYear = InstallmentsInYear.of(offer.getCoveredInstallments(), today);
        DiscountCostEstimate estimate = catalogPort.estimateCost(new DiscountCostQuery(offer.getDiscountDefinitionId(), offer.offering(),
                offer.terms(), installmentsInYear));
        return estimate.cost().orElse(offer.getEstimatedCost());
    }

    private static OfferingReference offeringOf(DiscountCatalogItem item, Long programId, Long courseId) {
        if (item.scope().isPresent()) {
            OfferingReference scope = item.scope().get();
            boolean mismatch = (programId != null && !programId.equals(scope.programId())) || (courseId != null && !courseId.equals(scope.courseId()));
            if (mismatch) {
                throw new DiscountOfferScopeInvalidException();
            }
            return scope;
        }
        try {
            return new OfferingReference(programId, courseId);
        } catch (IllegalArgumentException invalid) {
            throw new DiscountOfferScopeInvalidException();
        }
    }

    private static Optional<DiscountTerms> requestedTerms(DiscountOfferTermsRequest request) {
        if (request == null) {
            return Optional.empty();
        }
        try {
            if (request.percent() != null && request.amount() == null) {
                return Optional.of(DiscountTerms.ofPercentage(request.percent()));
            }
            if (request.amount() != null && request.percent() == null) {
                return Optional.of(DiscountTerms.ofAmount(request.amount()));
            }
        } catch (IllegalArgumentException | BadRequestException invalid) {
            throw new DiscountOfferTermsInvalidException();
        }
        throw new DiscountOfferTermsInvalidException();
    }
}
