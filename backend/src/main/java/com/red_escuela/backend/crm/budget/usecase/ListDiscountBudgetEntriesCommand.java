package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryFilter;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntrySort;

public record ListDiscountBudgetEntriesCommand(Long budgetId, DiscountBudgetEntryFilter filter,
                                               DiscountBudgetEntrySort sort, int page, int size) {
}
