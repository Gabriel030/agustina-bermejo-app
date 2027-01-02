package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.CatalogPriced;

import com.red_escuela.backend.enrollment.api.CourseInstallmentCharge;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record CourseAdmissionPreviewResponse(Long courseId, boolean requiresPayment, Money amount, List<String> installmentPeriods,
                                             List<Installment> installments, List<Installment> remainingInstallments)
        implements CatalogPriced<CourseAdmissionPreviewResponse> {

    @Override
    public CourseAdmissionPreviewResponse withoutPrices() {
        return new CourseAdmissionPreviewResponse(courseId, false, null, List.of(), List.of(), List.of());
    }

    @Schema(name = "CourseAdmissionInstallmentResponse")
    public record Installment(String period, Money amount) {
        public static Installment from(CourseInstallmentCharge charge) {
            return new Installment(charge.period().toString(), charge.amount());
        }
    }
}
