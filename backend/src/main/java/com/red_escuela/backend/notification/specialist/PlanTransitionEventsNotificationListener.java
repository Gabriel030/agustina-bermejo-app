package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.notification.domain.PersonRecipient;
import com.red_escuela.backend.identity.entity.Person;
import jakarta.persistence.EntityManager;
import com.red_escuela.backend.enrollment.events.EnrollmentPlanTransitionedEvent;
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

    static final String TRANSITIONED_HANDLER = "PlanTransitionEventsNotificationListener.notifyStudentOfPlanTransition";

    private final ProcessedEffectGuard effectGuard;
    private final ApplicationEventPublisher eventPublisher;
    private final EntityManager entityManager;

    public PlanTransitionEventsNotificationListener(ProcessedEffectGuard effectGuard,
                                                    ApplicationEventPublisher eventPublisher,
                                                    EntityManager entityManager) {
        this.entityManager = entityManager;
        this.effectGuard = effectGuard;
        this.eventPublisher = eventPublisher;
    }

    @ApplicationModuleListener
    public void notifyPlanTransitionBatchSuggested(PlanTransitionBatchSuggestedEvent event) {
        effectGuard.runEffectOnce(event, SUGGESTED_HANDLER, () -> eventPublisher.publishEvent(
                new BillingOperationNotification(NotificationType.PLAN_TRANSITION_BATCH_SUGGESTED, messageOf(event),
                        List.of(NotificationTopic.PLAN_TRANSITION_SUPERVISION), "PlanTransitionBatch", event.batchId())));
    }

    @ApplicationModuleListener
    public void notifyStudentOfPlanTransition(EnrollmentPlanTransitionedEvent event) {
        effectGuard.runEffectOnce(event, TRANSITIONED_HANDLER, () -> eventPublisher.publishEvent(
                new BillingOperationNotification(NotificationType.ENROLLMENT_PLAN_TRANSITIONED,
                        "Tu inscripción pasó al plan «" + event.toPlanName() + "».",
                        List.of(new PersonRecipient(entityManager.getReference(Person.class, event.studentPersonId()))),
                        "ProgramEnrollment", event.programEnrollmentId())));
    }

    static String messageOf(PlanTransitionBatchSuggestedEvent event) {
        return "Hay un lote sugerido de pase de plan en vista previa: " + event.outOfTermStudents()
                + " alumno(s) fuera de plazo de «" + event.fromPlanName() + "» pueden pasar a «" + event.toPlanName()
                + "». Nada se aplica hasta que el Director lo apruebe.";
    }
}
