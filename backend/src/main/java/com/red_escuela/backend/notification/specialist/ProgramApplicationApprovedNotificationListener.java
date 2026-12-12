package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.notification.domain.ProgramApplicationApprovedNotification;
import com.red_escuela.backend.notification.domain.NotificationTopic;
import com.red_escuela.backend.notification.domain.BillingOperationNotification;
import com.red_escuela.backend.enrollment.events.AdmissionEnrollmentStalledEvent;
import com.red_escuela.backend.enrollment.events.ProgramApplicationApprovedEvent;
import com.red_escuela.backend.enrollment.events.ProgramApplicationReceivedEvent;
import com.red_escuela.backend.enrollment.events.ProgramApplicationRejectedEvent;
import com.red_escuela.backend.notification.domain.PersonRecipient;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import jakarta.persistence.EntityManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProgramApplicationApprovedNotificationListener {
    static final String APPROVED_HANDLER = "ProgramApplicationApprovedNotificationListener.notifyStudentOfApprovedApplication";
    static final String REJECTED_HANDLER = "ProgramApplicationApprovedNotificationListener.notifyStudentOfRejectedApplication";
    static final String RECEIVED_HANDLER = "ProgramApplicationApprovedNotificationListener.notifySecretariatOfReceivedApplication";
    static final String STALLED_HANDLER = "ProgramApplicationApprovedNotificationListener.notifySecretariatOfStalledEnrollment";

    private final ProcessedEffectGuard effectGuard;
    private final ApplicationEventPublisher eventPublisher;
    private final EntityManager entityManager;

    public ProgramApplicationApprovedNotificationListener(ProcessedEffectGuard effectGuard, ApplicationEventPublisher eventPublisher,
                                                          EntityManager entityManager) {
        this.effectGuard = effectGuard;
        this.eventPublisher = eventPublisher;
        this.entityManager = entityManager;
    }

    @ApplicationModuleListener
    public void notifyStudentOfApprovedApplication(ProgramApplicationApprovedEvent event) {
        effectGuard.runEffectOnce(event, APPROVED_HANDLER, () -> eventPublisher.publishEvent(
                new ProgramApplicationApprovedNotification(event.applicationId(),
                entityManager.getReference(Person.class, event.studentPersonId()), event.programName())));
    }

    @ApplicationModuleListener
    public void notifyStudentOfRejectedApplication(ProgramApplicationRejectedEvent event) {
        effectGuard.runEffectOnce(event, REJECTED_HANDLER, () -> eventPublisher.publishEvent(new BillingOperationNotification(
                NotificationType.PROGRAM_APPLICATION_REJECTED, rejectionMessageOf(event.programName(), event.reason()),
                List.of(new PersonRecipient(entityManager.getReference(Person.class, event.studentPersonId()))),
                "ProgramEnrollmentApplication", event.applicationId())));
    }

    static String rejectionMessageOf(String programName, String reason) {
        String message = "No pudimos aprobar tu solicitud para " + programName + ".";
        return reason == null || reason.isBlank() ? message : message + " Motivo: " + reason.trim();
    }

    @ApplicationModuleListener
    public void notifySecretariatOfReceivedApplication(ProgramApplicationReceivedEvent event) {
        effectGuard.runEffectOnce(event, RECEIVED_HANDLER, () -> eventPublisher.publishEvent(new BillingOperationNotification(
                NotificationType.PROGRAM_APPLICATION_RECEIVED,
                "Nueva solicitud de ingreso: " + event.studentFullName() + " pidió " + event.programName(),
                List.of(NotificationTopic.ENROLLMENT_SECRETARIAT), "ProgramEnrollmentApplication", event.applicationId())));
    }

    @ApplicationModuleListener
    public void notifySecretariatOfStalledEnrollment(AdmissionEnrollmentStalledEvent event) {
        effectGuard.runEffectOnce(event, STALLED_HANDLER, () -> eventPublisher.publishEvent(new BillingOperationNotification(
                NotificationType.PROGRAM_ENROLLMENT_STALLED,
                "No pudimos inscribir a " + event.studentFullName() + " en " + event.programName()
                        + " después de confirmar el pago de la matrícula de ingreso (solicitud " + event.applicationId()
                        + "). Revisá la inscripción manualmente.",
                List.of(NotificationTopic.ENROLLMENT_SECRETARIAT), "ProgramEnrollmentApplication", event.applicationId())));
    }
}
