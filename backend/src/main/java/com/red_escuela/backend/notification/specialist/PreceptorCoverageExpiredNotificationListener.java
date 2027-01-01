package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.identity.events.PreceptorCoverageExpiredEvent;
import com.red_escuela.backend.notification.domain.ActivePermissionRecipient;
import com.red_escuela.backend.notification.domain.ClosureNotification;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PreceptorCoverageExpiredNotificationListener {
    static final String NOTIFY_PRECEPTOR_COVERAGE_EXPIRED_HANDLER = "PreceptorCoverageExpiredNotificationListener.notifyPreceptorCoverageExpired";
    static final String PERSON_ENTITY_TYPE = "Person";

    private final ProcessedEffectGuard effectGuard;
    private final ApplicationEventPublisher eventPublisher;

    public PreceptorCoverageExpiredNotificationListener(ProcessedEffectGuard effectGuard, ApplicationEventPublisher eventPublisher) {
        this.effectGuard = effectGuard;
        this.eventPublisher = eventPublisher;
    }

    @ApplicationModuleListener
    public void notifyPreceptorCoverageExpired(PreceptorCoverageExpiredEvent event) {
        effectGuard.runEffectOnce(event, NOTIFY_PRECEPTOR_COVERAGE_EXPIRED_HANDLER,
                () -> eventPublisher.publishEvent(new ClosureNotification(NotificationType.PRECEPTOR_COVERAGE_EXPIRED,
                        messageOf(event),
                        List.of(new ActivePermissionRecipient("notice.preceptor_coverage_expired")),
                        PERSON_ENTITY_TYPE, event.holderPersonId())));
    }

    private static String messageOf(PreceptorCoverageExpiredEvent event) {
        String targets = event.targetCount() == 1 ? "1 comisión o cohorte" : event.targetCount() + " comisiones o cohortes";
        return "Venció el reemplazo de " + event.holderName() + " por " + event.replacementName() + " (" + targets
                + ", hasta el " + event.endsOn() + "). Desde ahora las ve solo el titular.";
    }
}
