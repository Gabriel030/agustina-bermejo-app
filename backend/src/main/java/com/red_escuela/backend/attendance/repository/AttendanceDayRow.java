package com.red_escuela.backend.attendance.repository;

import com.red_escuela.backend.attendance.entity.AttendanceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AttendanceDayRow(Long enrollmentId, Long sectionId, LocalDate classDate, AttendanceStatus status, BigDecimal absenceWeight) {
}
