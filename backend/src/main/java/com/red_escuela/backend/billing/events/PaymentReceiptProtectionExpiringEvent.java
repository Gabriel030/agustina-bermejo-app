package com.red_escuela.backend.billing.events;

import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DeduplicableDomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record PaymentReceiptProtectionExpiringEvent(UUID eventId, String correlationId, Instant occurredAt, Long receiptId, Long paymentId, Long invoiceId,
                                               LocalDate uploadedOn, int pendingBusinessDays) implements DeduplicableDomainEvent {

    public static PaymentReceiptProtectionExpiringEvent expiringFor(Long receiptId, Long paymentId, Long invoiceId, LocalDate uploadedOn, int pendingBusinessDays) {
        return new PaymentReceiptProtectionExpiringEvent(UUID.randomUUID(), CorrelationIds.current(), ApplicationTime.instant(), receiptId, paymentId, invoiceId,
                uploadedOn, pendingBusinessDays);
    }
}
