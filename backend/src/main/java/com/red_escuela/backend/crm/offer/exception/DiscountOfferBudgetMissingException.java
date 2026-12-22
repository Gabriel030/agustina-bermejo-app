package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountOfferBudgetMissingException extends ConflictException {

    public DiscountOfferBudgetMissingException() {
        super("No hay presupuesto cargado para esta categoría en el período actual");
    }
}
