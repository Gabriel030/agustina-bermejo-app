package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountOfferNotRequestedException extends ConflictException {

    public DiscountOfferNotRequestedException() {
        super("La oferta ya no está pendiente de decisión");
    }
}
