package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.notification.entity.NotificationType;

import java.util.List;

public record GradesSubmittedForAuthorizationNotification(Long sectionId, String sectionName, String gradeTypeLabel,
                                                          int sequenceNumber) implements DomainNotificationEvent {
    @Override
    public NotificationType type() {
        return NotificationType.GRADES_SUBMITTED_FOR_AUTHORIZATION;
    }

    @Override
    public String message() {
        return "Notas pendientes de autorización: " + gradeTypeLabel + " " + sequenceNumber + " en " + sectionName;
    }

    @Override
    public List<NotificationRecipient> recipients() {
        return List.of(NotificationTopic.GRADE_PUBLICATION_AUTHORIZATION);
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
