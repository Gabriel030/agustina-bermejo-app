package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.academicstructure.events.PlanCorrectionConfirmedEvent;
import com.red_escuela.backend.academicstructure.events.PlanCorrectionConfirmedEvent.AffectedStudent;
import com.red_escuela.backend.academicstructure.events.PlanCorrectionConfirmedEvent.Effect;
import com.red_escuela.backend.enrollment.api.EnrollmentStudentFinder;
import com.red_escuela.backend.identity.api.PreceptorScopeFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.domain.ClosureNotification;
import com.red_escuela.backend.notification.domain.NotificationRecipient;
import com.red_escuela.backend.notification.domain.PersonRecipient;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import jakarta.persistence.EntityManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class PlanCorrectionNotificationListener {
    static final String HANDLER = "PlanCorrectionNotificationListener.notifyPlanCorrectionConfirmed";
    static final String RELATED_ENTITY = "PlanStructureCorrection";
    private static final String CLOSING = " Lo que ya aprobaste o cursaste no cambia. Ante dudas, consultá en Secretaría.";

    private final ProcessedEffectGuard effectGuard;
    private final ApplicationEventPublisher eventPublisher;
    private final EnrollmentStudentFinder enrollmentStudentFinder;
    private final PreceptorScopeFinder preceptorScopeFinder;
    private final EntityManager entityManager;

    public PlanCorrectionNotificationListener(ProcessedEffectGuard effectGuard, ApplicationEventPublisher eventPublisher,
            EnrollmentStudentFinder enrollmentStudentFinder, PreceptorScopeFinder preceptorScopeFinder,
            EntityManager entityManager) {
        this.effectGuard = effectGuard;
        this.eventPublisher = eventPublisher;
        this.enrollmentStudentFinder = enrollmentStudentFinder;
        this.preceptorScopeFinder = preceptorScopeFinder;
        this.entityManager = entityManager;
    }

    @ApplicationModuleListener
    public void notifyPlanCorrectionConfirmed(PlanCorrectionConfirmedEvent event) {
        effectGuard.runEffectOnce(event, HANDLER, () -> {
            event.students().forEach(student -> notifyStudent(event, student));
            notifyPreceptors(event);
        });
    }

    private void notifyStudent(PlanCorrectionConfirmedEvent event, AffectedStudent student) {
        enrollmentStudentFinder.findStudentPersonIdByProgramEnrollmentId(student.programEnrollmentId())
                .ifPresent(personId -> publish(NotificationType.PLAN_CORRECTION_STUDENT, studentMessageOf(event, student),
                        personId, event.correctionId()));
    }

    private void notifyPreceptors(PlanCorrectionConfirmedEvent event) {
        Map<Long, List<AffectedStudent>> studentsByPreceptor = new LinkedHashMap<>();
        event.students().forEach(student -> preceptorScopeFinder.responsiblePersonIdsOfCohort(student.programCohortId())
                .forEach(preceptorId -> studentsByPreceptor.computeIfAbsent(preceptorId, id -> new ArrayList<>())
                        .add(student)));
        studentsByPreceptor.forEach((preceptorId, students) -> publish(NotificationType.PLAN_CORRECTION_PRECEPTOR,
                preceptorMessageOf(event, students), preceptorId, event.correctionId()));
    }

    private void publish(NotificationType type, String message, Long personId, Long correctionId) {
        List<NotificationRecipient> recipients = List.of(new PersonRecipient(entityManager.getReference(Person.class, personId)));
        eventPublisher.publishEvent(new ClosureNotification(type, message, recipients, RELATED_ENTITY, correctionId));
    }

    static String studentMessageOf(PlanCorrectionConfirmedEvent event, AffectedStudent student) {
        String head = "Se corrigió el plan de estudios " + event.planName() + ": " + event.changeSummary() + ". ";
        return head + studentEffectOf(student) + CLOSING;
    }

    private static String studentEffectOf(AffectedStudent student) {
        if (student.effect() == Effect.CAN_NOW_ENROLL) {
            return "Ahora podés anotarte en " + student.subjectName() + ".";
        }
        if (student.effect() == Effect.NOW_FAILING) {
            return "Ahora, para anotarte en " + student.subjectName() + ", necesitás tener aprobada "
                    + student.missingPrerequisiteName() + ".";
        }
        return "Tu egreso pendiente deja de cumplirse: ahora falta cumplir un requisito del plan.";
    }

    static String preceptorMessageOf(PlanCorrectionConfirmedEvent event, List<AffectedStudent> students) {
        long canNowEnroll = students.stream().filter(student -> student.effect() == Effect.CAN_NOW_ENROLL).count();
        long nowFailing = students.stream().filter(student -> student.effect() == Effect.NOW_FAILING).count();
        return "Se corrigió el plan " + event.planName() + ": " + event.changeSummary() + ". Afecta a " + students.size()
                + " alumnos de tus cohortes: " + canNowEnroll + " pueden anotarse a algo nuevo y " + nowFailing
                + " pasan a incumplir un requisito. La lista completa está en el historial del plan.";
    }
}
