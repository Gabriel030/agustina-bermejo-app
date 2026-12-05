package com.red_escuela.backend.attendance.api;

import com.red_escuela.backend.identity.api.StudentAttendanceRisk;

import java.time.LocalDate;

public record AttendanceRiskRowView(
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
        AttendanceStanding standing,
        LocalDate lastClassDate) {
}
