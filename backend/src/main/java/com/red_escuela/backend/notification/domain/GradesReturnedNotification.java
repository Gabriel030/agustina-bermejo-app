package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.entity.NotificationType;

import java.util.List;

public record GradesReturnedNotification(Long sectionId, String sectionName, String gradeTypeLabel, int sequenceNumber,
                                         String reason, Person teacher) implements DomainNotificationEvent {
    @Override
    public NotificationType type() {
        return NotificationType.GRADES_RETURNED;
    }

    @Override
    public String message() {
        return "Se devolvieron tus notas de " + gradeTypeLabel + " " + sequenceNumber + " en " + sectionName + ": " + reason;
    }

    @Override
    public List<NotificationRecipient> recipients() {
        return List.of(new PersonRecipient(teacher));
    }

    @Override
    public String relatedEntityType() {
        return "Section";
    }

    @Override
    public Long relatedEntityId() {
        return sectionId;
    }
}
