package com.red_escuela.backend.billing.recipient.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class BillingRecipientCuitRequiredException extends BadRequestException {

    public BillingRecipientCuitRequiredException() {
        super("Esta condición frente al IVA exige un CUIT");
    }
}
