package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.domain.AttendanceRegime;

public record UpdateProgramAttendanceRegimeCommand(Long programId, AttendanceRegime regime, Integer classHourMinutes) {
}
