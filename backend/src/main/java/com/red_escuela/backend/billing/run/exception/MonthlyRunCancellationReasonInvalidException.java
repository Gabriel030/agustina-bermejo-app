package com.red_escuela.backend.billing.run.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class MonthlyRunCancellationReasonInvalidException extends BadRequestException {

    public MonthlyRunCancellationReasonInvalidException() {
        super("The cancellation reason must have between 10 and 500 characters");
    }
}
