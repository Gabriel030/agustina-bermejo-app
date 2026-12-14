package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryFilter;

public record GetDiscountBudgetEntryFacetsCommand(Long budgetId, DiscountBudgetEntryFilter filter) {
}
