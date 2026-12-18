package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class ProspectLossReasonRequiredException extends BadRequestException {
    public ProspectLossReasonRequiredException() {
        super("Para marcar un interesado como perdido hay que elegir el motivo");
    }
}
