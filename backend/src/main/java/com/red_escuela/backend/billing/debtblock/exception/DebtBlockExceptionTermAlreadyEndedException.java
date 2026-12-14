package com.red_escuela.backend.billing.debtblock.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class DebtBlockExceptionTermAlreadyEndedException extends ConflictException {

    public DebtBlockExceptionTermAlreadyEndedException(Long termId) {
        super("El período " + termId + " ya terminó o no tiene fecha de fin: no se puede otorgar una habilitación para él");
    }
}
