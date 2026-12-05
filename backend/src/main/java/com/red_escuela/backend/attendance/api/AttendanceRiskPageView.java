package com.red_escuela.backend.attendance.api;

import java.util.List;

public record AttendanceRiskPageView(List<AttendanceRiskRowView> rows, long totalElements) {
}
