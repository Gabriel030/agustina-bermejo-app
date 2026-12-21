package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountOfferAlreadyOpenException extends ConflictException {

    public DiscountOfferAlreadyOpenException() {
        super("Esta persona ya tiene una oferta abierta en esta categoría");
    }
}
