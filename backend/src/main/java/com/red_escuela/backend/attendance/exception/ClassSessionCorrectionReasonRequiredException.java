package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class ClassSessionCorrectionReasonRequiredException extends BadRequestException {
    public ClassSessionCorrectionReasonRequiredException() {
        super("Indicá el motivo de la corrección del tema");
    }
}
