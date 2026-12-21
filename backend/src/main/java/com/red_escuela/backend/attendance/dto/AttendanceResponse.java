package com.red_escuela.backend.attendance.dto;

import com.red_escuela.backend.attendance.entity.Attendance;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record AttendanceResponse(
        Long id, Long enrollmentId, LocalDate classDate, String status,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String justificationReason, @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String justificationAttachmentUrl, @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime justifiedAt,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String justificationRejectionReason,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate justificationDeadline,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean justifiable,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long absenceTypeId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String absenceTypeName) {

    public static AttendanceResponse from(Attendance attendance) {
        return from(attendance, null, null);
    }

    public static AttendanceResponse from(Attendance attendance, LocalDate justificationDeadline, Boolean justifiable) {
        Long enrollmentId = attendance.getProgramSubjectSectionEnrollment() != null
                ? attendance.getProgramSubjectSectionEnrollment().getId()
                : attendance.getCourseSubjectSectionEnrollment().getId();
        return new AttendanceResponse(
                attendance.getId(),
                enrollmentId,
                attendance.getClassDate(),
                attendance.getStatus().name(),
                attendance.getJustificationReason(),
                attendance.getJustificationAttachmentUrl(),
                attendance.getJustifiedAt(),
                attendance.getJustificationRejectionReason(),
                justificationDeadline,
                justifiable,
                attendance.getAbsenceType() == null ? null : attendance.getAbsenceType().getId(),
                attendance.getAbsenceType() == null ? null : attendance.getAbsenceType().getName());
    }
}
