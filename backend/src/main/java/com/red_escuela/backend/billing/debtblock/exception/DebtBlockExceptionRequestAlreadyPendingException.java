package com.red_escuela.backend.billing.debtblock.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DebtBlockExceptionRequestAlreadyPendingException extends ConflictException {

    public DebtBlockExceptionRequestAlreadyPendingException(Long studentId, Long termId) {
        super("El alumno " + studentId + " ya tiene un pedido de habilitación pendiente para el período " + termId);
    }
}
