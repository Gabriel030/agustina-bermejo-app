package com.red_escuela.backend.crm.collection.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class PaymentPromiseDateInPastException extends BadRequestException {

    public PaymentPromiseDateInPastException() {
        super("La fecha prometida no puede ser anterior a hoy");
    }
}
