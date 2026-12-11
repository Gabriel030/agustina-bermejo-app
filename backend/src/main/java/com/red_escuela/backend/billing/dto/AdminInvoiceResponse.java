package com.red_escuela.backend.billing.dto;

import com.red_escuela.backend.billing.authorization.domain.PendingInvoiceAuthorization;
import com.red_escuela.backend.billing.authorization.dto.PendingAuthorizationResponse;
import com.red_escuela.backend.billing.invoice.dto.AdminInvoiceLineResponse;
import com.red_escuela.backend.billing.invoice.dto.PriceBreakdownCreditNoteResponse;
import com.red_escuela.backend.billing.invoice.service.InvoicePaymentShare;
import com.red_escuela.backend.billing.invoice.service.InvoiceView;
import com.red_escuela.backend.billing.entity.BankTransferReceipt;
import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record AdminInvoiceResponse(
        Long id, String invoiceNumber, String invoiceType, String documentType, String documentStatus,
        String paymentStatus, LocalDate issueDate, LocalDate dueDate, String currency,
        Money linesTotalAmount, Money discountsTotalAmount, Money totalAmount, Money paidAmount,
        Money creditedAmount, Money outstandingAmount, List<AdminInvoiceLineResponse> lines,
        String issuingReason, String discardedReason,
        Long studentId, String studentDni, ProductRef productRef,
        String description, Long subjectId, Long examBoardRegistrationId,
        LocalDateTime paymentDate, String paymentMethod,
        List<AdminInvoicePaymentResponse> payments, List<AdminInvoiceReceiptResponse> receipts,
        List<PriceBreakdownCreditNoteResponse> creditNotes, List<PendingAuthorizationResponse> pendingAuthorizations) {

    public static AdminInvoiceResponse of(InvoiceView view, List<BankTransferReceipt> receipts, Map<Long, String> uploaderNamesByPersonId,
                                          List<PendingInvoiceAuthorization> pendingAuthorizations) {
        InvoiceResponse base = InvoiceResponse.from(view);
        Map<Long, Long> receiptIdByPaymentId = receipts.stream()
                .filter(receipt -> receipt.getPaymentId() != null)
                .collect(Collectors.toMap(receipt -> receipt.getPaymentId(), BankTransferReceipt::getId, (first, second) -> first));
        List<AdminInvoicePaymentResponse> payments = view.paymentShares().stream()
                .filter(InvoicePaymentShare::isConfirmed)
                .sorted(InvoicePaymentShare.CHRONOLOGICAL.reversed())
                .map(share -> AdminInvoicePaymentResponse.from(share, receiptIdByPaymentId))
                .toList();
        return new AdminInvoiceResponse(
                base.id(), base.invoiceNumber(), base.invoiceType(), base.documentType(), base.documentStatus(),
                base.paymentStatus(), base.issueDate(), base.dueDate(), base.currency(),
                base.linesTotalAmount(), base.discountsTotalAmount(), base.totalAmount(), base.paidAmount(),
                base.creditedAmount(), base.outstandingAmount(), view.invoice().getLines().stream().map(AdminInvoiceLineResponse::from).toList(),
                base.issuingReason(), base.discardedReason(),
                base.studentId(), base.studentDni(), base.productRef(),
                base.description(), base.subjectId(), base.examBoardRegistrationId(),
                base.paymentDate(), base.paymentMethod(),
                payments, receipts.stream().map(receipt -> AdminInvoiceReceiptResponse.from(receipt, uploaderNamesByPersonId)).toList(),
                base.creditNotes(), pendingAuthorizations.stream().map(PendingAuthorizationResponse::from).toList());
    }
}
