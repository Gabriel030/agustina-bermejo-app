package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountBudgetPeriodOverlapException extends ConflictException {

    public DiscountBudgetPeriodOverlapException() {
        super("Ya existe un presupuesto para esa categoría en ese período");
    }
}
