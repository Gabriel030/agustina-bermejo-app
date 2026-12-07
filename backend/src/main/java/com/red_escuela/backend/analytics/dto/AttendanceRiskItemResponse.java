package com.red_escuela.backend.analytics.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.shared.domain.Percentage;

import java.time.LocalDate;

public record AttendanceRiskItemResponse(
        Long enrollmentId,
        Long studentId,
        String firstName,
        String lastName,
        String documentNumber,
        Long programId,
        String programName,
        String subjectName,
        String sectionName,
        @Schema(description = "Valores posibles: NONE, NEAR_LIMIT, FREE. En este listado solo NEAR_LIMIT y FREE.")
        String risk,
        Percentage absencePercent,
        Percentage maxAbsencePercent,
        long classesHeld,
        long countableAbsences,
        Integer remainingAbsences,
        LocalDate lastClassDate) {
}
