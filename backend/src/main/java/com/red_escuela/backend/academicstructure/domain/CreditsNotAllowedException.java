package com.red_escuela.backend.academicstructure.domain;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class CreditsNotAllowedException extends BadRequestException {
    private static final String MESSAGE_FORMAT = "La carrera no usa créditos: «%s» debe ser 0 o no informarse (se recibió %d)";

    private CreditsNotAllowedException(String message) {
        super(message);
    }

    public static CreditsNotAllowedException of(String field, int credits) {
        return new CreditsNotAllowedException(String.format(MESSAGE_FORMAT, field, credits));
    }
}
