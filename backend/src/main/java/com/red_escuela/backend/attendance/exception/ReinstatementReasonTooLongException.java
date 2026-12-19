package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class ReinstatementReasonTooLongException extends UnprocessableEntityException {
    public ReinstatementReasonTooLongException(int maxLength) {
        super("El motivo no puede superar los " + maxLength + " caracteres");
    }
}
