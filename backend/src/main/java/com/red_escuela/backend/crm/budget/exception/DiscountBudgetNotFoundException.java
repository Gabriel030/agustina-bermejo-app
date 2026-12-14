package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class DiscountBudgetNotFoundException extends NotFoundException {

    public DiscountBudgetNotFoundException(Long budgetId) {
        super("No existe el presupuesto de descuentos " + budgetId);
    }
}
