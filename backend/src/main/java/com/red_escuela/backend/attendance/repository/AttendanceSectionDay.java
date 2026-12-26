package com.red_escuela.backend.attendance.repository;

import java.time.LocalDate;

public record AttendanceSectionDay(Long sectionId, LocalDate classDate) {
}
