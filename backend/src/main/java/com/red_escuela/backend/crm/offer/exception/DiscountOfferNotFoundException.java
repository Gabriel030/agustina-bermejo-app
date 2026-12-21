package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class DiscountOfferNotFoundException extends NotFoundException {

    public DiscountOfferNotFoundException(Long offerId) {
        super("No existe la oferta de descuento " + offerId);
    }
}
