package com.red_escuela.backend.billing.debtblock.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class FinalExamRegistrationBlockedByDebtException extends ConflictException {

    public FinalExamRegistrationBlockedByDebtException() {
        super("No puede inscribirse por deuda pendiente");
    }
}
