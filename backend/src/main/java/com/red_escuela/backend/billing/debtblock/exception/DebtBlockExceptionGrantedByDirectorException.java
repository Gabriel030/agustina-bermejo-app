package com.red_escuela.backend.billing.debtblock.exception;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class DebtBlockExceptionGrantedByDirectorException extends ForbiddenException {

    public DebtBlockExceptionGrantedByDirectorException(Long exceptionId) {
        super("La habilitación " + exceptionId + " la otorgó el Director o el Subdirector y solo ellos pueden revocarla");
    }
}
