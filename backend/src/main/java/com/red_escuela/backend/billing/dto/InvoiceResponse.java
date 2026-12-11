package com.red_escuela.backend.billing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.billing.invoice.dto.InvoiceLineResponse;
import com.red_escuela.backend.billing.invoice.dto.PriceBreakdownCreditNoteResponse;
import com.red_escuela.backend.billing.invoice.service.InvoicePaymentShare;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceAmounts;
import com.red_escuela.backend.billing.invoice.domain.InvoiceLine;
import com.red_escuela.backend.billing.invoice.service.InvoiceView;
import com.red_escuela.backend.enrollment.api.EnrollmentHeader;
import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record InvoiceResponse(
        Long id, String invoiceNumber, String invoiceType, String documentType, String documentStatus,
        String paymentStatus, LocalDate issueDate, LocalDate dueDate, String currency,
        Money linesTotalAmount, Money discountsTotalAmount, Money totalAmount, Money paidAmount,
        Money creditedAmount, Money outstandingAmount, List<InvoiceLineResponse> lines,
        String issuingReason, @Schema(nullable = true) String discardedReason,
        Long studentId, String studentDni, ProductRef productRef,
        String description, Long subjectId, Long examBoardRegistrationId,
        LocalDateTime paymentDate, String paymentMethod,
        List<PriceBreakdownCreditNoteResponse> creditNotes) {

    public static InvoiceResponse from(InvoiceView view) {
        Invoice invoice = view.invoice();
        InvoiceLine line = invoice.getPrimaryLine();
        Long studentId = null;
        String studentDni = null;
        ProductRef productRef = null;
        EnrollmentHeader courseEnrollment = view.courseEnrollment();
        EnrollmentHeader programEnrollment = view.programEnrollment();
        if (courseEnrollment != null) {
            studentId = courseEnrollment.studentId();
            studentDni = courseEnrollment.studentDni();
            productRef = new ProductRef("COURSE", courseEnrollment.offeringId(), courseEnrollment.enrollmentId());
        } else if (programEnrollment != null) {
            studentId = programEnrollment.studentId();
            studentDni = programEnrollment.studentDni();
            productRef = new ProductRef("PROGRAM", programEnrollment.offeringId(), programEnrollment.enrollmentId());
        }
        InvoicePaymentShare latest = view.paymentShares().stream().max(InvoicePaymentShare.CHRONOLOGICAL).orElse(null);
        InvoiceAmounts amounts = invoice.getAmounts();
        return new InvoiceResponse(
                invoice.getId(), invoice.getInvoiceNumber() == null ? null : invoice.getInvoiceNumber().value(),
                invoice.getInvoiceType().name(), invoice.getDocumentType().name(), invoice.getDocumentStatus().name(),
                invoice.getPaymentStatus() == null ? null : invoice.getPaymentStatus().name(), invoice.getIssueDate(), invoice.getDueDate(), invoice.currency().name(),
                amounts.linesTotal().value(), amounts.discountsTotal().value(), amounts.total().value(), amounts.paidAmount().value(),
                amounts.creditedAmount().value(), amounts.outstandingAmount().value(),
                invoice.getLines().stream().map(InvoiceLineResponse::from).toList(),
                invoice.getIssuingReason().name(), invoice.getDiscardedReason(),
                studentId, studentDni, productRef,
                line.getConcept(), line.getSubjectId(), line.getExamBoardRegistrationId(),
                latest == null ? null : latest.paidAt(), latest == null ? null : latest.method(),
                view.creditNoteShares().stream().map(share -> new PriceBreakdownCreditNoteResponse(share.creditNoteId(), share.creditNoteNumber(),
                        share.amountApplied(), "Nota de crédito " + share.creditNoteNumber())).toList());
    }
}
