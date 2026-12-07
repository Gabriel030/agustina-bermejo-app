package com.red_escuela.backend.analytics.usecase.attendancerisk;

import com.red_escuela.backend.analytics.dto.AttendanceRiskCountResponse;

public interface CountAttendanceRiskUseCase {
    AttendanceRiskCountResponse count(CountAttendanceRiskCommand command);
}
