package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountOfferProspectLostException extends ConflictException {

    public DiscountOfferProspectLostException() {
        super("No se puede ofrecer un descuento a un interesado marcado como perdido");
    }
}
