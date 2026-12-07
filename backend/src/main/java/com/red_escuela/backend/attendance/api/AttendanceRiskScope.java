package com.red_escuela.backend.attendance.api;

public record AttendanceRiskScope(Long programId, Long termId, AttendanceRiskStatus status) {

    public AttendanceRiskScope(Long programId, Long termId) {
        this(programId, termId, null);
    }

    String statusName() {
        return status == null ? null : status.name();
    }
}
