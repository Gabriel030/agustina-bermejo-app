package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.notification.domain.NotificationTopic;
import com.red_escuela.backend.notification.domain.BillingOperationNotification;
import com.red_escuela.backend.billing.events.PaymentReceiptProtectionExpiringEvent;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PaymentReceiptProtectionExpiringNotificationListener {
    static final String ADMINISTRATIVE_HANDLER = "PaymentReceiptProtectionExpiringNotificationListener.notifyAdministrative";

    private final ProcessedEffectGuard effectGuard;
    private final ApplicationEventPublisher eventPublisher;

    public PaymentReceiptProtectionExpiringNotificationListener(ProcessedEffectGuard effectGuard, ApplicationEventPublisher eventPublisher) {
        this.effectGuard = effectGuard;
        this.eventPublisher = eventPublisher;
    }

    @ApplicationModuleListener
    public void notifyAdministrative(PaymentReceiptProtectionExpiringEvent event) {
        effectGuard.runEffectOnce(event, ADMINISTRATIVE_HANDLER, () -> eventPublisher.publishEvent(new BillingOperationNotification(
                NotificationType.PAYMENT_RECEIPT_REVIEW_OVERDUE,
                "Hay un comprobante de transferencia que lleva " + event.pendingBusinessDays() + " días hábiles sin decidirse (subido el " + event.uploadedOn()
                        + "). Ya no protege a la cuota en el próximo corte. Revisalo en la bandeja de comprobantes.",
                List.of(NotificationTopic.PAYMENT_PROOF_SECRETARIAT), "BankTransferReceipt", event.receiptId())));
    }
}
