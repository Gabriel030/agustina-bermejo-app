package com.red_escuela.backend.billing.run.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class MonthlyRunCancellationNotAllowedException extends ConflictException {

    public MonthlyRunCancellationNotAllowedException(Long monthlyRunId, String why) {
        super("Monthly invoice run " + monthlyRunId + " does not accept a batch cancellation: " + why);
    }
}
