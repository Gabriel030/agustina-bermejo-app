package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.identity.events.PreceptorWithdrawnEvent;
import com.red_escuela.backend.notification.domain.ActiveStaffRolesRecipient;
import com.red_escuela.backend.notification.domain.ClosureNotification;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PreceptorWithdrawnNotificationListener {
    static final String NOTIFY_PRECEPTOR_WITHDRAWN_HANDLER = "PreceptorWithdrawnNotificationListener.notifyPreceptorWithdrawn";
    static final String PERSON_ENTITY_TYPE = "Person";

    private final ProcessedEffectGuard effectGuard;
    private final ApplicationEventPublisher eventPublisher;

    public PreceptorWithdrawnNotificationListener(ProcessedEffectGuard effectGuard, ApplicationEventPublisher eventPublisher) {
        this.effectGuard = effectGuard;
        this.eventPublisher = eventPublisher;
    }

    @ApplicationModuleListener
    public void notifyPreceptorWithdrawn(PreceptorWithdrawnEvent event) {
        effectGuard.runEffectOnce(event, NOTIFY_PRECEPTOR_WITHDRAWN_HANDLER,
                () -> eventPublisher.publishEvent(new ClosureNotification(NotificationType.PRECEPTOR_WITHDRAWN,
                        messageOf(event),
                        List.of(new ActiveStaffRolesRecipient("DIRECTOR", "ADMINISTRATIVO", "SUBDIRECTOR")),
                        PERSON_ENTITY_TYPE, event.personId())));
    }

    private static String messageOf(PreceptorWithdrawnEvent event) {
        int count = event.orphanedAssignments().size();
        String assignments = count == 1 ? "1 asignación" : count + " asignaciones";
        return "Se dio de baja a " + event.preceptorName() + ", que tenía " + assignments
                + " de preceptor. Quedan sin preceptor activo hasta que se reasignen.";
    }
}
