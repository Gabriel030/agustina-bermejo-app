package com.red_escuela.backend.attendance.usecase.teacher;

import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;

import java.time.LocalTime;

public record RecordTeacherAttendanceCommand(
        Long classSessionId, Long instructorId, TeacherAttendanceStatus status, LocalTime arrivalTime,
        String justificationReason) {
}
