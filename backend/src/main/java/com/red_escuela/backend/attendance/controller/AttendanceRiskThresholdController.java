package com.red_escuela.backend.attendance.controller;

import com.red_escuela.backend.attendance.dto.AttendanceRiskThresholdSettingResponse;
import com.red_escuela.backend.attendance.dto.UpdateAttendanceRiskThresholdSettingRequest;
import com.red_escuela.backend.attendance.usecase.risk.GetAttendanceRiskThresholdSettingUseCase;
import com.red_escuela.backend.attendance.usecase.risk.UpdateAttendanceRiskThresholdSettingUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AttendanceRiskThresholdController {

    private final GetAttendanceRiskThresholdSettingUseCase getSetting;
    private final UpdateAttendanceRiskThresholdSettingUseCase updateSetting;

    public AttendanceRiskThresholdController(GetAttendanceRiskThresholdSettingUseCase getSetting,
                                             UpdateAttendanceRiskThresholdSettingUseCase updateSetting) {
        this.getSetting = getSetting;
        this.updateSetting = updateSetting;
    }

    @GetMapping("/attendance/risk-threshold-settings")
    @RequiresPermission(code = "attendance.configure_risk_threshold")
    public AttendanceRiskThresholdSettingResponse getSetting() {
        return getSetting.getAttendanceRiskThresholdSetting();
    }

    @PutMapping("/attendance/risk-threshold-settings")
    @RequiresPermission(code = "attendance.configure_risk_threshold")
    public AttendanceRiskThresholdSettingResponse updateSetting(@Valid @RequestBody UpdateAttendanceRiskThresholdSettingRequest request) {
        return updateSetting.updateAttendanceRiskThresholdSetting(request.nearLimitPercent());
    }
}
