package com.red_escuela.backend.crm.offer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.shared.domain.Money;

public record DiscountOfferEstimateResponse(Money estimatedCost, boolean budgetAvailable, @Schema(nullable = true) Money categoryBalance, boolean overBudget) {
}
