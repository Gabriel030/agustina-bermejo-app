package com.red_escuela.backend.crm.budget.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountBudgetCeilingReachedException extends ConflictException {

    public DiscountBudgetCeilingReachedException() {
        super("La partida llegó a su tope: el monto no entra en el saldo disponible");
    }
}
