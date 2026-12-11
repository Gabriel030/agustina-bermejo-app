package com.red_escuela.backend.billing.dto;

import com.red_escuela.backend.billing.service.InvoiceWithReceipts;
import com.red_escuela.backend.billing.api.EnrollmentPaymentStandingView;
import com.red_escuela.backend.enrollment.api.EnrollmentHeader;

import java.time.LocalDateTime;
import java.util.List;

public record MeEnrollmentBillingStatusResponse(String paymentStatus, LocalDateTime paymentStatusUpdatedAt,
                   List<MeInvoiceResponse> invoices,
                   String enrollmentType, Long enrollmentId,
                   String productName, Long productId) {

    public static MeEnrollmentBillingStatusResponse ofCourse(EnrollmentHeader enrollment, EnrollmentPaymentStandingView standing, List<InvoiceWithReceipts> invoices) {
        return new MeEnrollmentBillingStatusResponse(
                EnrollmentPaymentStandingView.statusOrUpToDate(standing).name(), EnrollmentPaymentStandingView.statusChangedAtOrNull(standing),
                invoices.stream().map(i -> MeInvoiceResponse.of(i.view(), i.receipts())).toList(),
                "COURSE", enrollment.enrollmentId(), enrollment.offeringName(), enrollment.offeringId());
    }

    public static MeEnrollmentBillingStatusResponse ofProgram(EnrollmentHeader enrollment, EnrollmentPaymentStandingView standing, List<InvoiceWithReceipts> invoices) {
        return new MeEnrollmentBillingStatusResponse(
                EnrollmentPaymentStandingView.statusOrUpToDate(standing).name(), EnrollmentPaymentStandingView.statusChangedAtOrNull(standing),
                invoices.stream().map(i -> MeInvoiceResponse.of(i.view(), i.receipts())).toList(),
                "PROGRAM", enrollment.enrollmentId(), enrollment.offeringName(), enrollment.offeringId());
    }
}
