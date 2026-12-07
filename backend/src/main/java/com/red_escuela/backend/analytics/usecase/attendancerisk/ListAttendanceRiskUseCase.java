package com.red_escuela.backend.analytics.usecase.attendancerisk;

import com.red_escuela.backend.analytics.dto.AttendanceRiskItemResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListAttendanceRiskUseCase {
    PageResponse<AttendanceRiskItemResponse> list(ListAttendanceRiskCommand command);
}
