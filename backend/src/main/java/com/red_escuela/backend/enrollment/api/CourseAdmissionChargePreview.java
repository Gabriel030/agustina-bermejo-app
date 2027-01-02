package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.shared.domain.Money;

import java.util.List;

public record CourseAdmissionChargePreview(Outcome outcome, Money amount, Long existingInvoiceId, String denials,
                                           List<CourseInstallmentCharge> installments, List<CourseInstallmentCharge> remainingInstallments) {

    public enum Outcome {
        CHARGEABLE, ALREADY_CHARGED, REJECTED
    }

    public static CourseAdmissionChargePreview chargeable(Money amount, List<CourseInstallmentCharge> installments,
                                                      List<CourseInstallmentCharge> remainingInstallments) {
        return new CourseAdmissionChargePreview(Outcome.CHARGEABLE, amount, null, null, installments, remainingInstallments);
    }

    public static CourseAdmissionChargePreview alreadyCharged(Long invoiceId) {
        return new CourseAdmissionChargePreview(Outcome.ALREADY_CHARGED, null, invoiceId, null, List.of(), List.of());
    }

    public static CourseAdmissionChargePreview rejected(String denials) {
        return new CourseAdmissionChargePreview(Outcome.REJECTED, null, null, denials, List.of(), List.of());
    }
}
