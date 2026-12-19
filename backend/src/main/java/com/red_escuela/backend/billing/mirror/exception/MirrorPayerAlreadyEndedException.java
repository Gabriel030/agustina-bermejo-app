package com.red_escuela.backend.billing.mirror.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class MirrorPayerAlreadyEndedException extends ConflictException {

    public MirrorPayerAlreadyEndedException(Long id) {
        super("La marca de pago por fuera " + id + " ya fue quitada");
    }
}
