package com.red_escuela.backend.analytics.usecase.attendancerisk;

import com.red_escuela.backend.attendance.api.AttendanceRiskStatus;

public record CountAttendanceRiskCommand(Long programId, Long termId, AttendanceRiskStatus status) {
}
