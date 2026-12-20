package com.red_escuela.backend.billing.api;

public record OverdueContactEntry(Long studentId, int oldestDaysOverdue, int overdueInstallments) {
}
