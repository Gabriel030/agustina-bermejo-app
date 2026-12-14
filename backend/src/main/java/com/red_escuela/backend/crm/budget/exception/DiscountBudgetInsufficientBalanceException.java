package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountBudgetInsufficientBalanceException extends ConflictException {

    public DiscountBudgetInsufficientBalanceException() {
        super("El presupuesto no tiene saldo suficiente para este monto");
    }
}
