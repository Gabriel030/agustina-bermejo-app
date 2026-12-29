package com.red_escuela.backend.billing.run.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

public record BillingRunAlertResponse(BillingRunAlertType type, LocalDate businessDate, Long nightlyRunId, String message,
                                      @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long monthlyInvoiceRunId) {
}
