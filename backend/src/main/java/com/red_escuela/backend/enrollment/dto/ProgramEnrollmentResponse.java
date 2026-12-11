package com.red_escuela.backend.enrollment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;

import java.time.LocalDateTime;

public record ProgramEnrollmentResponse(
        Long id, Long studentId, Long programId, String programName, String status,
        LocalDateTime enrollmentDate, @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime completionDate,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String cohortCode) {

    public static ProgramEnrollmentResponse from(ProgramEnrollment programEnrollment) {
        return new ProgramEnrollmentResponse(
                programEnrollment.getId(),
                programEnrollment.getStudent().getId(),
                programEnrollment.getProgram().getId(),
                programEnrollment.getProgram().getName(),
                programEnrollment.getStatus() == null ? null : programEnrollment.getStatus().name(),
                programEnrollment.getEnrollmentDate(),
                programEnrollment.getCompletionDate(),
                programEnrollment.getProgramCohort() == null ? null : programEnrollment.getProgramCohort().getCode());
    }
}
