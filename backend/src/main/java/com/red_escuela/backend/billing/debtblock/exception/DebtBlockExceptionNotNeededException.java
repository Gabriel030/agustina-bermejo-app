package com.red_escuela.backend.billing.debtblock.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DebtBlockExceptionNotNeededException extends ConflictException {

    public DebtBlockExceptionNotNeededException(Long studentId) {
        super("El alumno " + studentId + " no está bloqueado por deuda en ese contexto: no hay nada que habilitar");
    }
}
