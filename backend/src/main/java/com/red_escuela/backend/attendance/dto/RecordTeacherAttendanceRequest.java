package com.red_escuela.backend.attendance.dto;

import com.red_escuela.backend.attendance.domain.TeacherAttendanceStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record RecordTeacherAttendanceRequest(
        @NotNull TeacherAttendanceStatus status, LocalTime arrivalTime, String justificationReason) {
}
