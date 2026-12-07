package com.red_escuela.backend.enrollment.api;

import java.time.LocalDateTime;

public record AdmissionReceiptView(String status, LocalDateTime uploadedAt) {

    private static final String APPROVED = "APPROVED";
    private static final String APPLIED_TO_DEBT = "APPLIED_TO_DEBT";

    public boolean isApproved() {
        return APPROVED.equals(status) || APPLIED_TO_DEBT.equals(status);
    }
}
