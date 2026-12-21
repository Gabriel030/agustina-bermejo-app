package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class DiscountOfferTermsInvalidException extends UnprocessableEntityException {

    public DiscountOfferTermsInvalidException() {
        super("Las condiciones del descuento no son válidas para esta oferta");
    }
}
