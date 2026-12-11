package com.red_escuela.backend.billing.dto;

import com.red_escuela.backend.billing.service.InvoiceWithReceipts;
import com.red_escuela.backend.billing.api.EnrollmentPaymentStandingView;
import com.red_escuela.backend.enrollment.api.EnrollmentHeader;

import java.time.LocalDateTime;
import java.util.List;

public record AdminEnrollmentBillingStatusResponse(String paymentStatus, LocalDateTime paymentStatusUpdatedAt,
                   List<AdminInvoiceResponse> invoices,
                   String enrollmentType, Long enrollmentId,
                   String productName, Long productId) {

    public static AdminEnrollmentBillingStatusResponse ofCourse(EnrollmentHeader enrollment, EnrollmentPaymentStandingView standing, List<InvoiceWithReceipts> invoices) {
        return new AdminEnrollmentBillingStatusResponse(
                EnrollmentPaymentStandingView.statusOrUpToDate(standing).name(), EnrollmentPaymentStandingView.statusChangedAtOrNull(standing),
                invoices.stream().map(i -> AdminInvoiceResponse.of(i.view(), i.receipts(), i.uploaderNamesByPersonId(), i.pendingAuthorizations())).toList(),
                "COURSE", enrollment.enrollmentId(), enrollment.offeringName(), enrollment.offeringId());
    }

    public static AdminEnrollmentBillingStatusResponse ofProgram(EnrollmentHeader enrollment, EnrollmentPaymentStandingView standing, List<InvoiceWithReceipts> invoices) {
        return new AdminEnrollmentBillingStatusResponse(
                EnrollmentPaymentStandingView.statusOrUpToDate(standing).name(), EnrollmentPaymentStandingView.statusChangedAtOrNull(standing),
                invoices.stream().map(i -> AdminInvoiceResponse.of(i.view(), i.receipts(), i.uploaderNamesByPersonId(), i.pendingAuthorizations())).toList(),
                "PROGRAM", enrollment.enrollmentId(), enrollment.offeringName(), enrollment.offeringId());
    }
}
