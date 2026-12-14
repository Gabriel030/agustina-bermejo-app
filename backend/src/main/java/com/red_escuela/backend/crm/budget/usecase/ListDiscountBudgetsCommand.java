package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetFilter;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetSort;

public record ListDiscountBudgetsCommand(DiscountBudgetFilter filter, DiscountBudgetSort sort, int page, int size) {
}
