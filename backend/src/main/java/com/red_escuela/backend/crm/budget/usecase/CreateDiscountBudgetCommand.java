package com.red_escuela.backend.crm.budget.usecase;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetLine;
import com.red_escuela.backend.shared.domain.Money;

public record CreateDiscountBudgetCommand(DiscountBudgetLine line, int year, Money limit) {
}
