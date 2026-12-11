package com.red_escuela.backend.attendance.dto;

import com.red_escuela.backend.shared.domain.Percentage;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TeacherAttendanceReportResponse(
        Long instructorId, LocalDate from, LocalDate to, int recordedClasses, int classesWithoutSchedule,
        BigDecimal presentHours, BigDecimal lateHours, BigDecimal absentHours, BigDecimal justifiedHours,
        BigDecimal scheduledHours,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Percentage attendancePercent,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Percentage punctualityPercent) {
}
