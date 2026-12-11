package com.red_escuela.backend.billing.dto;

import com.red_escuela.backend.billing.invoice.service.InvoiceView;
import com.red_escuela.backend.billing.api.EnrollmentPaymentStandingView;
import com.red_escuela.backend.enrollment.api.EnrollmentHeader;

import java.time.LocalDateTime;
import java.util.List;

public record EnrollmentBillingStatusResponse(String paymentStatus, LocalDateTime paymentStatusUpdatedAt,
                                              List<InvoiceResponse> invoices,
                                              String enrollmentType, Long enrollmentId,
                                              String productName, Long productId) {

    public static EnrollmentBillingStatusResponse ofCourse(EnrollmentHeader enrollment, EnrollmentPaymentStandingView standing, List<InvoiceView> invoices) {
        return new EnrollmentBillingStatusResponse(
                EnrollmentPaymentStandingView.statusOrUpToDate(standing).name(), EnrollmentPaymentStandingView.statusChangedAtOrNull(standing),
                invoices.stream().map(InvoiceResponse::from).toList(),
                "COURSE", enrollment.enrollmentId(), enrollment.offeringName(), enrollment.offeringId());
    }

    public static EnrollmentBillingStatusResponse ofProgram(EnrollmentHeader enrollment, EnrollmentPaymentStandingView standing, List<InvoiceView> invoices) {
        return new EnrollmentBillingStatusResponse(
                EnrollmentPaymentStandingView.statusOrUpToDate(standing).name(), EnrollmentPaymentStandingView.statusChangedAtOrNull(standing),
                invoices.stream().map(InvoiceResponse::from).toList(),
                "PROGRAM", enrollment.enrollmentId(), enrollment.offeringName(), enrollment.offeringId());
    }
}
