package com.red_escuela.backend.billing.recipient.exception;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class BillingRecipientMinorNotAllowedException extends ForbiddenException {

    public BillingRecipientMinorNotAllowedException() {
        super("Un alumno menor de edad no puede cargar sus datos de facturación");
    }
}
