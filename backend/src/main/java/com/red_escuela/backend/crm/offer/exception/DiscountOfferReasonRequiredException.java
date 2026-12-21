package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountOfferReasonRequiredException extends ConflictException {

    public DiscountOfferReasonRequiredException() {
        super("Hace falta indicar el motivo");
    }
}
