package com.red_escuela.backend.attendance.usecase.risk;

import com.red_escuela.backend.attendance.dto.AttendanceRiskThresholdSettingResponse;
import com.red_escuela.backend.attendance.specialist.AttendanceRiskThresholdSettingEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetAttendanceRiskThresholdSettingService implements GetAttendanceRiskThresholdSettingUseCase {
    private final AttendanceRiskThresholdSettingEditor editor;

    public GetAttendanceRiskThresholdSettingService(AttendanceRiskThresholdSettingEditor editor) {
        this.editor = editor;
    }

    @Override
    public AttendanceRiskThresholdSettingResponse getAttendanceRiskThresholdSetting() {
        return editor.read();
    }
}
