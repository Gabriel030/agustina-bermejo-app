package com.red_escuela.backend.analytics.usecase.attendancerisk;

import com.red_escuela.backend.attendance.api.AttendanceRiskSort;
import com.red_escuela.backend.attendance.api.AttendanceRiskStatus;

public record ListAttendanceRiskCommand(Long programId, Long termId, AttendanceRiskStatus status, String query,
                                        AttendanceRiskSort sort, boolean descending, int page, int size) {
}
