package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class DiscountOfferTypeNotOfferableException extends UnprocessableEntityException {

    public DiscountOfferTypeNotOfferableException() {
        super("Solo se pueden ofrecer becas y descuentos individuales");
    }
}
