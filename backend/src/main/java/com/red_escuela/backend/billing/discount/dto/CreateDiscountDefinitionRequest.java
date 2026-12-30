package com.red_escuela.backend.billing.discount.dto;


import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionDraft;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.shared.domain.MonetaryAdjustment;
import com.red_escuela.backend.shared.domain.Money;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.lang.Nullable;

import java.time.LocalDate;

public record CreateDiscountDefinitionRequest(String name, DiscountDefinitionType discountType, InvoiceType applicableInvoiceType, @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Obligatorio salvo en becas, donde lo fija cada otorgamiento; en respuestas puede venir null") MonetaryAdjustment calculation,
                                              @Nullable Integer installmentsTotal, LocalDate availableFrom, @Nullable LocalDate availableUntil, Integer priority,
                                              @Schema(nullable = true, description = "Opcional; puede venir null") @Nullable Money capPerInvoice, @Nullable Long programId, @Nullable Long programCohortId, @Nullable Long courseId,
                                              @Nullable LocalDate enrollmentWindowFrom, @Nullable LocalDate enrollmentWindowTo, @Nullable Integer quota,
                                              @Schema(description = "Solo en pronto pago: día del mes hasta el cual se paga a tiempo (1 a 28); en otros tipos va null") @Nullable Integer earlyPaymentLimitDay) {

    private static final int PRIORITY_REJECTED_BY_POLICY = 0;

    public DiscountDefinitionDraft toDraft() {
        return new DiscountDefinitionDraft(name, discountType, applicableInvoiceType, calculation, installmentsTotal, availableFrom, availableUntil,
                priority == null ? PRIORITY_REJECTED_BY_POLICY : priority, capPerInvoice, programId, programCohortId, courseId, enrollmentWindowFrom, enrollmentWindowTo, quota, earlyPaymentLimitDay);
    }
}
