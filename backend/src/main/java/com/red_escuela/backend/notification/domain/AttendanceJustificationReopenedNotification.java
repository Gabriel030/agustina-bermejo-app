package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.entity.NotificationType;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record AttendanceJustificationReopenedNotification(Long attendanceId, Person student, LocalDate classDate, String subjectName, boolean pendingReview) implements DomainNotificationEvent {
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public NotificationType type() {
        return NotificationType.ATTENDANCE_JUSTIFICATION_REOPENED;
    }

    @Override
    public String message() {
        return "Se revirtió la decisión sobre tu justificación de la inasistencia del " + classDate.format(DAY_FORMAT) + " en " + subjectName
                + (pendingReview ? ". Vuelve a estar en revisión." : ". La inasistencia figura como ausente.");
    }

    @Override
    public List<NotificationRecipient> recipients() {
        return List.of(new PersonRecipient(student));
    }

    @Override
    public String relatedEntityType() {
        return "Attendance";
    }

    @Override
    public Long relatedEntityId() {
        return attendanceId;
    }
}
