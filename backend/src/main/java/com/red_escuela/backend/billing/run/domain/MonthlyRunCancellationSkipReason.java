package com.red_escuela.backend.billing.run.domain;

public enum MonthlyRunCancellationSkipReason {
    ALREADY_CANCELLED,
    NOT_ISSUED,
    PAID,
    WITH_CREDIT_NOTE,
    GATEWAY_COLLECTION,
    UNDER_REVIEW,
    NOT_CANCELLABLE
}
