package com.red_escuela.backend.crm.collection.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class PaymentPromiseAmountInvalidException extends BadRequestException {

    public PaymentPromiseAmountInvalidException() {
        super("El monto prometido tiene que ser mayor a cero");
    }
}
