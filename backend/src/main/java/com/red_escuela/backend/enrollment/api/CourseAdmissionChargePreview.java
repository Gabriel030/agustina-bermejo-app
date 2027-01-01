package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.shared.domain.Money;

import java.time.YearMonth;
import java.util.List;

public record CourseAdmissionChargePreview(Outcome outcome, Money amount, Long existingInvoiceId, String denials,
                                           List<YearMonth> installmentPeriods) {

    public enum Outcome {
        CHARGEABLE, ALREADY_CHARGED, REJECTED
    }

    public static CourseAdmissionChargePreview chargeable(Money amount, List<YearMonth> installmentPeriods) {
        return new CourseAdmissionChargePreview(Outcome.CHARGEABLE, amount, null, null, installmentPeriods);
    }

    public static CourseAdmissionChargePreview alreadyCharged(Long invoiceId) {
        return new CourseAdmissionChargePreview(Outcome.ALREADY_CHARGED, null, invoiceId, null, List.of());
    }

    public static CourseAdmissionChargePreview rejected(String denials) {
        return new CourseAdmissionChargePreview(Outcome.REJECTED, null, null, denials, List.of());
    }
}
