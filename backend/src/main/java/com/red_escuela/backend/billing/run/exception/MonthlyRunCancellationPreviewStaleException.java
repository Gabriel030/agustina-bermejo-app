package com.red_escuela.backend.billing.run.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class MonthlyRunCancellationPreviewStaleException extends ConflictException {

    public MonthlyRunCancellationPreviewStaleException(Long previewId) {
        super("The invoices of the run changed after the cancellation preview " + previewId + " was taken");
    }
}
