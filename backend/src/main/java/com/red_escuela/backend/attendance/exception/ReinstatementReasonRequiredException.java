package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class ReinstatementReasonRequiredException extends UnprocessableEntityException {
    public ReinstatementReasonRequiredException() {
        super("Indicá el motivo de la reincorporación");
    }
}
