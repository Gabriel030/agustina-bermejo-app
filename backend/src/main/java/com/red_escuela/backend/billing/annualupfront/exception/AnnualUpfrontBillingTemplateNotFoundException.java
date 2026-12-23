package com.red_escuela.backend.billing.annualupfront.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class AnnualUpfrontBillingTemplateNotFoundException extends NotFoundException {
    public AnnualUpfrontBillingTemplateNotFoundException(String message) {
        super(message);
    }
}
