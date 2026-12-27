package com.red_escuela.backend.billing.recipient.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class BillingRecipientDniRequiresFinalConsumerException extends BadRequestException {

    public BillingRecipientDniRequiresFinalConsumerException() {
        super("El DNI solo se admite para consumidor final");
    }
}
