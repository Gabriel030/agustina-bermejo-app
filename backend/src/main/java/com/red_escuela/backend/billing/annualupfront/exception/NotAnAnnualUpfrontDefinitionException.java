package com.red_escuela.backend.billing.annualupfront.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class NotAnAnnualUpfrontDefinitionException extends UnprocessableEntityException {
    public NotAnAnnualUpfrontDefinitionException(String message) {
        super(message);
    }
}
