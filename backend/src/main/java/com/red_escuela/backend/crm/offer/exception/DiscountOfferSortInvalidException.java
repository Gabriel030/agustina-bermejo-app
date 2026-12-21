package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class DiscountOfferSortInvalidException extends BadRequestException {

    public DiscountOfferSortInvalidException(String sort) {
        super("El orden '" + sort + "' no es válido para este listado");
    }
}
