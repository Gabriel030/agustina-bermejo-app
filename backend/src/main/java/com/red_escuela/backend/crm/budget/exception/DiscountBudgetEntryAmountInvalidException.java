package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class DiscountBudgetEntryAmountInvalidException extends UnprocessableEntityException {

    public DiscountBudgetEntryAmountInvalidException() {
        super("El monto del movimiento tiene que ser mayor a cero");
    }
}
