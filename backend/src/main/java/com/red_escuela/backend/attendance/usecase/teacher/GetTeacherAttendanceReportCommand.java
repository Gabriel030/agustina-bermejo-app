package com.red_escuela.backend.attendance.usecase.teacher;

import java.time.LocalDate;

public record GetTeacherAttendanceReportCommand(
        Long requestedInstructorId, Long instructorIdIfDocente, LocalDate from, LocalDate to) {
}
