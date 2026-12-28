package com.red_escuela.backend.platform.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class UnknownMetricException extends BadRequestException {

    private static final String MESSAGE_FORMAT = "La métrica '%s' no existe";

    private UnknownMetricException(String name) {
        super(String.format(MESSAGE_FORMAT, name));
    }

    public static UnknownMetricException of(String name) {
        return new UnknownMetricException(name);
    }
}
