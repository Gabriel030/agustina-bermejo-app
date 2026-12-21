package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountOfferOverBudgetException extends ConflictException {

    public DiscountOfferOverBudgetException() {
        super("La oferta supera el saldo de la categoría: hace falta una excepción aprobada por Dirección");
    }
}
