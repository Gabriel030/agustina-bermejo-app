package com.red_escuela.backend.billing.events;

import com.red_escuela.backend.billing.entity.BankTransferReceipt;
import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;
import java.time.YearMonth;

public record PaymentReceiptRejectedEvent(String correlationId, Instant occurredAt, Long invoiceId, YearMonth invoicePeriod, String rejectionReason,
                                          Long payerPersonId) implements DomainEvent {

    public static PaymentReceiptRejectedEvent rejectedFor(BankTransferReceipt receipt, Long payerPersonId) {
        return new PaymentReceiptRejectedEvent(CorrelationIds.current(), ApplicationTime.instant(), receipt.getInvoice().getId(),
                receipt.getInvoice().getPeriod(), receipt.getRejectionReason(), payerPersonId);
    }
}
