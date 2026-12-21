package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DiscountOfferCostUnavailableException extends ConflictException {

    public DiscountOfferCostUnavailableException() {
        super("No hay un precio vigente para calcular el costo estimado de este descuento");
    }
}
