package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.enrollment.events.PlanTransitionBatchSuggestedEvent;
import com.red_escuela.backend.notification.domain.BillingOperationNotification;
import com.red_escuela.backend.notification.domain.NotificationTopic;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class PlanTransitionEventsNotificationListener {
    static final String SUGGESTED_HANDLER = "PlanTransitionEventsNotificationListener.notifyPlanTransitionBatchSuggested";

    private final ProcessedEffectGuard effectGuard;
    private final ApplicationEventPublisher eventPublisher;

    public PlanTransitionEventsNotificationListener(ProcessedEffectGuard effectGuard,
                                                    ApplicationEventPublisher eventPublisher) {
        this.effectGuard = effectGuard;
        this.eventPublisher = eventPublisher;
    }

    @ApplicationModuleListener
    public void notifyPlanTransitionBatchSuggested(PlanTransitionBatchSuggestedEvent event) {
        effectGuard.runEffectOnce(event, SUGGESTED_HANDLER, () -> eventPublisher.publishEvent(
                new BillingOperationNotification(NotificationType.PLAN_TRANSITION_BATCH_SUGGESTED, messageOf(event),
                        List.of(NotificationTopic.PLAN_TRANSITION_SUPERVISION), "PlanTransitionBatch", event.batchId())));
    }

    static String messageOf(PlanTransitionBatchSuggestedEvent event) {
        return "Hay un lote sugerido de pase de plan en vista previa: " + event.outOfTermStudents()
                + " alumno(s) fuera de plazo de «" + event.fromPlanName() + "» pueden pasar a «" + event.toPlanName()
                + "». Nada se aplica hasta que el Director lo apruebe.";
    }
}
