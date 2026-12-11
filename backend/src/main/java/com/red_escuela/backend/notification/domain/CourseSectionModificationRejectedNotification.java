package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.entity.NotificationType;

import java.util.List;

public record CourseSectionModificationRejectedNotification(Long sectionId, String courseName, String sectionName, String rejectionReason, Person requester) implements DomainNotificationEvent {
    @Override
    public NotificationType type() {
        return NotificationType.SECTION_MODIFICATION_REJECTED;
    }

    @Override
    public String message() {
        return "Tu pedido de cambio de horario de " + courseName + " · " + sectionName + " fue rechazado. Motivo: " + rejectionReason;
    }

    @Override
    public List<NotificationRecipient> recipients() {
        return List.of(new PersonRecipient(requester));
    }

    @Override
    public String relatedEntityType() {
        return "CourseSubjectSection";
    }

    @Override
    public Long relatedEntityId() {
        return sectionId;
    }
}
