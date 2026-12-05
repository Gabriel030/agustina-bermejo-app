package com.red_escuela.backend.analytics.dto;

import com.red_escuela.backend.identity.api.StudentAttendanceRisk;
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
        StudentAttendanceRisk risk,
        Percentage absencePercent,
        Percentage maxAbsencePercent,
        long classesHeld,
        long countableAbsences,
        Integer remainingAbsences,
        LocalDate lastClassDate) {
}
