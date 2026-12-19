package com.red_escuela.backend.attendance.usecase.reinstatement;

import com.red_escuela.backend.attendance.dto.ReinstatementSettingResponse;

public interface UpdateReinstatementSettingUseCase {
    ReinstatementSettingResponse updateReinstatementSetting(Integer maxPerStudentAndCycle);
}
