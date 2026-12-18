package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class DiscountBudgetCurrencyMismatchException extends UnprocessableEntityException {

    public DiscountBudgetCurrencyMismatchException() {
        super("La moneda no coincide con la del presupuesto");
    }
}
