package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountOfferStaleException extends ConflictException {

    public DiscountOfferStaleException(Long offerId) {
        super("La oferta " + offerId + " cambió desde que se abrió");
    }
}
