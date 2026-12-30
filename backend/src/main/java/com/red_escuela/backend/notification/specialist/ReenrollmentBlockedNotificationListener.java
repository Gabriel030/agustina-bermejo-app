package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.billing.events.ReenrollmentBlockedByPendingRequestEvent;
import com.red_escuela.backend.notification.domain.BillingOperationNotification;
import com.red_escuela.backend.notification.domain.NotificationTopic;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ReenrollmentBlockedNotificationListener {
    static final String DIRECTOR_HANDLER = "ReenrollmentBlockedNotificationListener.notifyDirector";

    private final ProcessedEffectGuard effectGuard;
    private final ApplicationEventPublisher eventPublisher;

    public ReenrollmentBlockedNotificationListener(ProcessedEffectGuard effectGuard, ApplicationEventPublisher eventPublisher) {
        this.effectGuard = effectGuard;
        this.eventPublisher = eventPublisher;
    }

    @ApplicationModuleListener
    public void notifyDirector(ReenrollmentBlockedByPendingRequestEvent event) {
        effectGuard.runEffectOnce(event, DIRECTOR_HANDLER, () -> eventPublisher.publishEvent(new BillingOperationNotification(
                NotificationType.AUTHORIZATION_REQUESTED,
                "Urgente: un pedido pendiente de nota de crédito o cancelación está frenando que un alumno vuelva a inscribirse. Decidilo en la bandeja de aprobaciones.",
                List.of(NotificationTopic.DIRECTOR_APPROVALS), null, null)));
    }
}
