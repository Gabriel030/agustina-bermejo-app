package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountBudgetExceptionReasonRequiredException extends ConflictException {

    public DiscountBudgetExceptionReasonRequiredException() {
        super("Una excepción sobre el tope necesita un motivo");
    }
}
