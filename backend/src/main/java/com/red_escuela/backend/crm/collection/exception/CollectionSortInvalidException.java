package com.red_escuela.backend.crm.collection.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class CollectionSortInvalidException extends BadRequestException {

    public CollectionSortInvalidException(String raw) {
        super("El orden pedido no es válido: " + raw);
    }
}
