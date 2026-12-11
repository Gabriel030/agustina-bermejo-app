package com.red_escuela.backend.attendance.usecase.teacher;

public record ListClassSessionTeacherAttendanceCommand(Long classSessionId, Long instructorIdIfDocente) {
}
