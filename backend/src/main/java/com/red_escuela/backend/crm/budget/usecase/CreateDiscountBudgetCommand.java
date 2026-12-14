package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.shared.domain.Money;

public record CreateDiscountBudgetCommand(DiscountBudgetCategory category, int year, int quarter, Money limit) {
}
