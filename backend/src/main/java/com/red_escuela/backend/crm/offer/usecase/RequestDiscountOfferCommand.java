package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferTermsRequest;

public record RequestDiscountOfferCommand(Long studentId, DiscountBudgetCategory category, Long discountDefinitionId, Long programId, Long courseId, DiscountOfferTermsRequest terms, Integer coveredInstallments) {
}
