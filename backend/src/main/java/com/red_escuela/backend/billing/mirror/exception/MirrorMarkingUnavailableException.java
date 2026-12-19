package com.red_escuela.backend.billing.mirror.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class MirrorMarkingUnavailableException extends NotFoundException {

    public MirrorMarkingUnavailableException() {
        super("La marca de alumnos que pagan por fuera no está disponible con la facturación en modo completo");
    }
}
