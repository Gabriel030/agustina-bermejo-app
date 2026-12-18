package com.red_escuela.backend.crm.budget.dto;

import com.red_escuela.backend.shared.domain.Money;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record ChangeDiscountBudgetLimitRequest(@NotNull @Valid Money limit, @NotNull Long version) {
}
