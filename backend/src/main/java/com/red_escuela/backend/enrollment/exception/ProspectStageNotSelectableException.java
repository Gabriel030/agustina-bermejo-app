package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class ProspectStageNotSelectableException extends BadRequestException {
    public ProspectStageNotSelectableException(String stage) {
        super("La etapa " + stage + " no se puede elegir a mano");
    }
}
