package com.red_escuela.backend.platform.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidMetricsRangeException extends BadRequestException {

    private static final String MESSAGE_FORMAT = "El rango de métricas no es válido: %s";

    private InvalidMetricsRangeException(String reason) {
        super(String.format(MESSAGE_FORMAT, reason));
    }

    public static InvalidMetricsRangeException of(String reason) {
        return new InvalidMetricsRangeException(reason);
    }
}
