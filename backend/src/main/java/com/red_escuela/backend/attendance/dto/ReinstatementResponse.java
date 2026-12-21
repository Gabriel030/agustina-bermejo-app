package com.red_escuela.backend.attendance.dto;

import com.red_escuela.backend.attendance.entity.AttendanceReinstatement;

import java.time.LocalDateTime;

public record ReinstatementResponse(
        Long id, Long programEnrollmentId, String reason, Long reinstatedById, LocalDateTime createdAt) {

    public static ReinstatementResponse from(AttendanceReinstatement reinstatement) {
        return new ReinstatementResponse(reinstatement.getId(), reinstatement.getProgramEnrollmentId(),
                reinstatement.getReason(), reinstatement.getReinstatedById(), reinstatement.getCreatedAt());
    }
}
