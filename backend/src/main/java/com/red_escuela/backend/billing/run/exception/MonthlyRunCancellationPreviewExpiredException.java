package com.red_escuela.backend.billing.run.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class MonthlyRunCancellationPreviewExpiredException extends ConflictException {

    public MonthlyRunCancellationPreviewExpiredException(Long previewId) {
        super("The cancellation preview " + previewId + " expired");
    }
}
