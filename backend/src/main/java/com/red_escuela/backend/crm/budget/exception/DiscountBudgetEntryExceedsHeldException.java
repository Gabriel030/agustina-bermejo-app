package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountBudgetEntryExceedsHeldException extends ConflictException {

    public DiscountBudgetEntryExceedsHeldException() {
        super("El monto supera lo que el presupuesto tiene reservado");
    }
}
