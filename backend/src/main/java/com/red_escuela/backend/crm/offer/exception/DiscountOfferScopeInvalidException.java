package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class DiscountOfferScopeInvalidException extends UnprocessableEntityException {

    public DiscountOfferScopeInvalidException() {
        super("La oferta debe indicar una carrera o un curso, y solo uno");
    }
}
