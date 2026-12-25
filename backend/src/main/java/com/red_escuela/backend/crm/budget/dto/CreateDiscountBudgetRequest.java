package com.red_escuela.backend.crm.budget.dto;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetLine;
import com.red_escuela.backend.shared.domain.Money;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateDiscountBudgetRequest(
        @NotNull DiscountBudgetLine line,
        @NotNull @Min(2020) @Max(2100) Integer year,
        @NotNull @Valid Money limit) {
}
