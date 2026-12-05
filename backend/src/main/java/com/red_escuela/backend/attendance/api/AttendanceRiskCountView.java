package com.red_escuela.backend.attendance.api;

public record AttendanceRiskCountView(long nearLimit, long free) {

    public long total() {
        return nearLimit + free;
    }
}
