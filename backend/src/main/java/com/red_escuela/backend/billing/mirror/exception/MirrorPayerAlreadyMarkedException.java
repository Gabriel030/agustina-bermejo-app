package com.red_escuela.backend.billing.mirror.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class MirrorPayerAlreadyMarkedException extends ConflictException {

    public MirrorPayerAlreadyMarkedException() {
        super("El alumno ya tiene una marca de pago por fuera vigente con ese alcance");
    }
}
