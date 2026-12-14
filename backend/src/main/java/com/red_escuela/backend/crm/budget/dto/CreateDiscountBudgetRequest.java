package com.red_escuela.backend.crm.budget.dto;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.shared.domain.Money;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateDiscountBudgetRequest(
        @NotNull DiscountBudgetCategory category,
        @NotNull @Min(2020) @Max(2100) Integer year,
        @NotNull @Min(1) @Max(4) Integer quarter,
        @NotNull @Valid Money limit) {
}
