package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class ClassSessionCorrectionReasonInvalidException extends BadRequestException {
    public ClassSessionCorrectionReasonInvalidException(int minLength, int maxLength) {
        super("El motivo de la corrección debe tener entre " + minLength + " y " + maxLength + " caracteres");
    }
}
