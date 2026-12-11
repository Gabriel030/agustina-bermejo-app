package com.red_escuela.backend.billing.debtblock.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DebtBlockExceptionAlreadyRevokedException extends ConflictException {

    public DebtBlockExceptionAlreadyRevokedException(Long id) {
        super("La habilitación " + id + " ya fue revocada");
    }
}
