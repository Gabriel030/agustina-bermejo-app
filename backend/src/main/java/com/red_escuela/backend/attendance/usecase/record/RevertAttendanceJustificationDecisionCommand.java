package com.red_escuela.backend.attendance.usecase.record;

public record RevertAttendanceJustificationDecisionCommand(Long attendanceId, String reason) {
}
