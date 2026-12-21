package com.red_escuela.backend.billing.run.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class MonthlyRunCancellationNotConfirmedException extends BadRequestException {

    public MonthlyRunCancellationNotConfirmedException() {
        super("The batch cancellation must be explicitly confirmed");
    }
}
