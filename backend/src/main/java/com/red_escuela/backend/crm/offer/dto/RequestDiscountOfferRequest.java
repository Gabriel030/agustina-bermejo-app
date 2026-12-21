package com.red_escuela.backend.crm.offer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RequestDiscountOfferRequest(
        @NotNull Long studentId,
        @NotNull DiscountBudgetCategory category,
        @NotNull Long discountDefinitionId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long programId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long courseId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Valid DiscountOfferTermsRequest terms,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Min(1) @Max(120) Integer coveredInstallments) {
}
