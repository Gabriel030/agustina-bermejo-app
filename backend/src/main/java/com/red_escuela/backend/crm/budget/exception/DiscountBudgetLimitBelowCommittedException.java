package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountBudgetLimitBelowCommittedException extends ConflictException {

    public DiscountBudgetLimitBelowCommittedException() {
        super("El tope no puede ser menor a lo ya reservado y consumido");
    }
}
