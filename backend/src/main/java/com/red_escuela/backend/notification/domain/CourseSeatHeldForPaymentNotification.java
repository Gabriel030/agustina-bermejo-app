package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.entity.NotificationType;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record CourseSeatHeldForPaymentNotification(Long enrollmentId, Person student, String courseName, LocalDateTime dueAt) implements DomainNotificationEvent {
    private static final DateTimeFormatter DUE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Override
    public NotificationType type() {
        return NotificationType.WAITLIST_PROMOTED;
    }

    @Override
    public String message() {
        return "Tenés un lugar reservado en " + courseName + ". Pagá las cuotas pendientes antes del " + DUE_FORMAT.format(dueAt)
                + " para quedar inscripto.";
    }

    @Override
    public List<NotificationRecipient> recipients() {
        return List.of(new PersonRecipient(student));
    }

    @Override
    public String relatedEntityType() {
        return "CourseEnrollment";
    }

    @Override
    public Long relatedEntityId() {
        return enrollmentId;
    }
}
