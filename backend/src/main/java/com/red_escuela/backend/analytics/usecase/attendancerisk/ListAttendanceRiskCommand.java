package com.red_escuela.backend.analytics.usecase.attendancerisk;

public record ListAttendanceRiskCommand(Long programId, Long termId, int page, int size) {
}
