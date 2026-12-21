package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountOfferNotEligibleException extends ConflictException {

    public DiscountOfferNotEligibleException() {
        super("El descuento no está en el catálogo vigente o no corresponde a la categoría");
    }
}
