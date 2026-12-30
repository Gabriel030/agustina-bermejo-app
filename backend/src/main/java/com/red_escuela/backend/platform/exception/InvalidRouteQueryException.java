package com.red_escuela.backend.platform.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidRouteQueryException extends BadRequestException {

    private static final String MESSAGE_FORMAT = "La consulta de rutas no es válida: %s";

    private InvalidRouteQueryException(String reason) {
        super(String.format(MESSAGE_FORMAT, reason));
    }

    public static InvalidRouteQueryException of(String reason) {
        return new InvalidRouteQueryException(reason);
    }
}
