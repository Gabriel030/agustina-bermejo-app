package com.red_escuela.backend.billing.debtblock.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DebtBlockExceptionAlreadyActiveException extends ConflictException {

    public DebtBlockExceptionAlreadyActiveException(Long studentId) {
        super("El alumno " + studentId + " ya tiene una habilitación vigente para ese bloqueo");
    }
}
