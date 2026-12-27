package com.red_escuela.backend.attendance.usecase.risk;

import com.red_escuela.backend.attendance.dto.AttendanceRiskThresholdSettingResponse;
import com.red_escuela.backend.shared.domain.Percentage;

public interface UpdateAttendanceRiskThresholdSettingUseCase {
    AttendanceRiskThresholdSettingResponse updateAttendanceRiskThresholdSetting(Percentage nearLimitPercent);
}
