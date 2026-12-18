package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountBudgetStaleException extends ConflictException {

    public DiscountBudgetStaleException(Long budgetId) {
        super("El presupuesto " + budgetId + " cambió desde que se abrió");
    }
}
