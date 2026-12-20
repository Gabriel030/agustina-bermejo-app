package com.red_escuela.backend.billing.run.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class MonthlyRunCancellationPreviewNotFoundException extends NotFoundException {

    public MonthlyRunCancellationPreviewNotFoundException(Long previewId) {
        super("Monthly run cancellation preview not found: " + previewId);
    }
}
