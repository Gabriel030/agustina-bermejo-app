package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class DiscountBudgetLimitInvalidException extends UnprocessableEntityException {

    public DiscountBudgetLimitInvalidException() {
        super("El tope del presupuesto tiene que ser mayor a cero");
    }
}
