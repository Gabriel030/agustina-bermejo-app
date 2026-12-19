package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.enrollment.events.InformativeSessionCancelledEvent;
import com.red_escuela.backend.enrollment.events.InformativeSessionChangedEvent;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.domain.BillingOperationNotification;
import com.red_escuela.backend.notification.domain.NotificationRecipient;
import com.red_escuela.backend.notification.domain.PersonRecipient;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import jakarta.persistence.EntityManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class InformativeSessionNotificationListener {
    static final String CANCELLED_HANDLER = "InformativeSessionNotificationListener.notifyRegisteredOfCancellation";
    static final String CHANGED_HANDLER = "InformativeSessionNotificationListener.notifyRegisteredOfChange";
    static final String SESSION_ENTITY_TYPE = "InformativeSession";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm");

    private final ProcessedEffectGuard effectGuard;
    private final ApplicationEventPublisher eventPublisher;
    private final EntityManager entityManager;

    public InformativeSessionNotificationListener(ProcessedEffectGuard effectGuard, ApplicationEventPublisher eventPublisher,
                                                  EntityManager entityManager) {
        this.effectGuard = effectGuard;
        this.eventPublisher = eventPublisher;
        this.entityManager = entityManager;
    }

    @ApplicationModuleListener
    public void notifyRegisteredOfCancellation(InformativeSessionCancelledEvent event) {
        effectGuard.runEffectOnce(event, CANCELLED_HANDLER, () -> publish(NotificationType.INFORMATIVE_SESSION_CANCELLED,
                cancellationMessageOf(event.title(), event.scheduledAt(), event.reason()), event.registeredPersonIds(), event.sessionId()));
    }

    @ApplicationModuleListener
    public void notifyRegisteredOfChange(InformativeSessionChangedEvent event) {
        effectGuard.runEffectOnce(event, CHANGED_HANDLER, () -> publish(NotificationType.INFORMATIVE_SESSION_CHANGED,
                changeMessageOf(event.title(), event.scheduledAt()), event.registeredPersonIds(), event.sessionId()));
    }

    static String cancellationMessageOf(String title, LocalDateTime scheduledAt, String reason) {
        String message = "Se canceló la reunión informativa \"" + title + "\" del " + DATE_TIME.format(scheduledAt) + ".";
        return reason == null ? message : message + " Motivo: " + reason;
    }

    static String changeMessageOf(String title, LocalDateTime scheduledAt) {
        return "Cambió la reunión informativa \"" + title + "\". Ahora es el " + DATE_TIME.format(scheduledAt)
                + ". Revisá la modalidad y el lugar en Reuniones informativas.";
    }

    private void publish(NotificationType type, String message, List<Long> personIds, Long sessionId) {
        if (personIds.isEmpty()) {
            return;
        }
        List<NotificationRecipient> recipients = personIds.stream()
                .<NotificationRecipient>map(personId -> new PersonRecipient(entityManager.getReference(Person.class, personId)))
                .toList();
        eventPublisher.publishEvent(new BillingOperationNotification(type, message, recipients, SESSION_ENTITY_TYPE, sessionId));
    }
}
