package com.red_escuela.backend.crm.offer.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetLine;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.DiscountTerms;
import com.red_escuela.backend.shared.pricing.OfferingReference;

import java.util.Optional;

public record DiscountOfferQuote(Long discountDefinitionId, String discountName, OfferingReference offering, Optional<DiscountTerms> terms,
                                 int coveredInstallments, Money cost, DiscountBudgetLine budgetLine) {
}
