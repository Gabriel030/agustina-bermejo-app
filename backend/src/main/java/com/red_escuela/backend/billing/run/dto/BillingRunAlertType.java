package com.red_escuela.backend.billing.run.dto;

public enum BillingRunAlertType {
    NIGHTLY_RUN_FAILED,
    NIGHTLY_RUN_COMPLETED_WITH_ERRORS,
    NIGHTLY_RUN_MISSED,
    MONTHLY_INVOICE_RUN_MISSED,
    MONTHLY_INVOICE_ITEM_RETRIES_EXHAUSTED
}
