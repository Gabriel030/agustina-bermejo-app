package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record AcademicOfferingCycleResponse(
        Long id,
        String status,
        Long termId,
        String termName,
        @Schema(nullable = true) Long programId,
        @Schema(nullable = true) String programName,
        @Schema(nullable = true) Long courseId,
        @Schema(nullable = true) String courseName,
        String createdByName,
        LocalDateTime createdAt,
        @Schema(nullable = true) String decidedByName,
        @Schema(nullable = true) LocalDateTime decidedAt,
        @Schema(nullable = true) String rejectionReason,
        @Schema(nullable = true) String submittedByName,
        @Schema(nullable = true) LocalDateTime submittedAt,
        long sectionCount,
        @Schema(nullable = true) LocalDate startDate,
        @Schema(nullable = true) LocalDate endDate,
        @Schema(nullable = true) LocalDateTime registrationStart,
        @Schema(nullable = true) LocalDateTime registrationEnd,
        @Schema(nullable = true) String teachingMode,
        @Schema(nullable = true) Integer capacity,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) List<String> sectionCodes,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) List<String> preceptorNames
) {
    public static AcademicOfferingCycleResponse from(AcademicOfferingCycle c, long sectionCount) {
        var period = c.getCoursePeriod();
        return new AcademicOfferingCycleResponse(
                c.getId(),
                c.getStatus().name(),
                c.getTerm().getId(),
                c.getTerm().getDescription(),
                c.getProgram() != null ? c.getProgram().getId() : null,
                c.getProgram() != null ? c.getProgram().getName() : null,
                c.getCourse() != null ? c.getCourse().getId() : null,
                c.getCourse() != null ? c.getCourse().getName() : null,
                c.getCreatedBy().getName() + " " + c.getCreatedBy().getLastname(),
                c.getCreatedAt(),
                c.getDecidedBy() != null ? c.getDecidedBy().getName() + " " + c.getDecidedBy().getLastname() : null,
                c.getDecidedAt(),
                c.getRejectionReason(),
                c.getSubmittedBy() != null ? c.getSubmittedBy().getName() + " " + c.getSubmittedBy().getLastname() : null,
                c.getSubmittedAt(),
                sectionCount,
                period != null ? period.getStartDate() : null,
                period != null ? period.getEndDate() : null,
                period != null ? period.getRegistrationStart() : null,
                period != null ? period.getRegistrationEnd() : null,
                c.getTeachingMode() != null ? c.getTeachingMode().name() : null,
                c.getCapacity(),
                List.of(),
                List.of()
        );
    }

    public AcademicOfferingCycleResponse withSections(List<String> codes, List<String> preceptors) {
        return new AcademicOfferingCycleResponse(id, status, termId, termName, programId, programName, courseId,
                courseName, createdByName, createdAt, decidedByName, decidedAt, rejectionReason, submittedByName,
                submittedAt, sectionCount, startDate, endDate, registrationStart, registrationEnd, teachingMode,
                capacity, codes, preceptors);
    }
}
