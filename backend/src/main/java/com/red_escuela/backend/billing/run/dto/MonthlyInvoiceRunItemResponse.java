package com.red_escuela.backend.billing.run.dto;

import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceEnrollmentType;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunItem;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunItemResult;
import com.red_escuela.backend.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

public record MonthlyInvoiceRunItemResponse(Long id, MonthlyInvoiceEnrollmentType enrollmentType, Long enrollmentId, MonthlyInvoiceRunItemResult result,
                                            String decisionCode, String errorCode, String message, int attempts, LocalDateTime nextRetryAt, List<Long> invoiceIds,
                                            @Schema(description = "Nombre completo del alumno de la inscripción; null si no se pudo resolver", nullable = true) String studentName,
                                            @Schema(description = "Correo del alumno; null si no tiene", nullable = true) String studentEmail,
                                            @Schema(description = "Concepto de lo emitido para la inscripción; null si el ítem no generó comprobantes", nullable = true) FeeType feeType,
                                            @Schema(description = "Importe neto emitido para la inscripción; null si el ítem no generó comprobantes", nullable = true) Money amount) {

    public static MonthlyInvoiceRunItemResponse of(MonthlyInvoiceRunItem item) {
        return of(item, MonthlyInvoiceRunItemDetails.EMPTY);
    }

    public static MonthlyInvoiceRunItemResponse of(MonthlyInvoiceRunItem item, MonthlyInvoiceRunItemDetails details) {
        return new MonthlyInvoiceRunItemResponse(item.getId(), item.getEnrollmentType(), item.getEnrollmentId(), item.getResult(), item.getDecisionCode(),
                item.getErrorCode(), item.getMessage(), item.getAttempts(), item.getNextRetryAt(), item.getInvoiceIds(),
                details.studentName(), details.studentEmail(), details.feeType(), details.amount());
    }
}
