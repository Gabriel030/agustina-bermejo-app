package com.red_escuela.backend.billing.mirror.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class MirrorPayerNotFoundException extends NotFoundException {

    public MirrorPayerNotFoundException(Long id) {
        super("No existe la marca de pago por fuera " + id);
    }
}
