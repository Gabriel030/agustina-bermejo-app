package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class DiscountOfferSelfApprovalException extends ForbiddenException {

    public DiscountOfferSelfApprovalException() {
        super("Quien pidió la oferta no puede decidirla");
    }
}
