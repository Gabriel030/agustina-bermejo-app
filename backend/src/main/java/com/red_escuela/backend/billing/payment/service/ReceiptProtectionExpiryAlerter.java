package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.collections.service.PendingReceiptProtectionWindow;
import com.red_escuela.backend.billing.events.PaymentReceiptProtectionExpiringEvent;
import com.red_escuela.backend.billing.payment.repository.BankTransferReceiptRecordRepository;
import com.red_escuela.backend.billing.payment.repository.BankTransferReceiptRecordRepository.ReceiptAwaitingReviewAlert;
import com.red_escuela.backend.academicstructure.api.BusinessDayCalendar;
import com.red_escuela.backend.billing.payment.domain.BusinessDayCounter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class ReceiptProtectionExpiryAlerter {
    private final BankTransferReceiptRecordRepository receipts;
    private final PendingReceiptProtectionWindow protectionWindow;
    private final BusinessDayCalendar businessDayCalendar;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public ReceiptProtectionExpiryAlerter(BankTransferReceiptRecordRepository receipts, PendingReceiptProtectionWindow protectionWindow,
                                          BusinessDayCalendar businessDayCalendar, ApplicationEventPublisher eventPublisher, Clock clock) {
        this.receipts = receipts;
        this.protectionWindow = protectionWindow;
        this.businessDayCalendar = businessDayCalendar;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public int alertExpiringProtections() {
        LocalDate today = LocalDate.now(clock);
        LocalDateTime now = LocalDateTime.now(clock);
        int cap = protectionWindow.protectionCapAsOf(today);
        BusinessDayCounter counter = BusinessDayCounter.remembering(businessDayCalendar::isBusinessDay);
        int alerted = 0;
        for (ReceiptAwaitingReviewAlert candidate : receipts.findPendingWithoutProtectionExpiryAlertUploadedBefore(today.minusDays(cap).plusDays(1).atStartOfDay())) {
            LocalDate uploadedOn = candidate.getUploadedAt().toLocalDate();
            int pendingBusinessDays = counter.countBusinessDaysAfter(uploadedOn, today);
            if (pendingBusinessDays >= cap && receipts.markProtectionExpiryAlertSent(candidate.getReceiptId(), now) == 1) {
                eventPublisher.publishEvent(PaymentReceiptProtectionExpiringEvent.expiringFor(candidate.getReceiptId(), candidate.getPaymentId(),
                        candidate.getInvoiceId(), uploadedOn, pendingBusinessDays));
                alerted++;
            }
        }
        return alerted;
    }
}
