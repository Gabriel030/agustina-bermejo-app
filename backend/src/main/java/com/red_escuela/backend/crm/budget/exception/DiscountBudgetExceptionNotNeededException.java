package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountBudgetExceptionNotNeededException extends ConflictException {

    public DiscountBudgetExceptionNotNeededException() {
        super("El monto entra en el saldo del presupuesto: no hace falta una excepción");
    }
}
