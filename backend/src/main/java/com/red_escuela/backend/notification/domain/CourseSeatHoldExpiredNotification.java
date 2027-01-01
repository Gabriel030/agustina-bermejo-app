package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.entity.NotificationType;

import java.util.List;

public record CourseSeatHoldExpiredNotification(Long enrollmentId, Person student, String courseName) implements DomainNotificationEvent {
    @Override
    public NotificationType type() {
        return NotificationType.COURSE_WAITLIST_EXPIRED;
    }

    @Override
    public String message() {
        return "Venció el plazo para pagar las cuotas de " + courseName + " y se liberó tu lugar.";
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
