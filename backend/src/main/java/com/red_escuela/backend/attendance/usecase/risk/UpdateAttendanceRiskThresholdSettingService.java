package com.red_escuela.backend.attendance.usecase.risk;

import com.red_escuela.backend.attendance.dto.AttendanceRiskThresholdSettingResponse;
import com.red_escuela.backend.attendance.specialist.AttendanceRiskThresholdSettingEditor;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.domain.Percentage;

@UseCase
public class UpdateAttendanceRiskThresholdSettingService implements UpdateAttendanceRiskThresholdSettingUseCase {
    private final AttendanceRiskThresholdSettingEditor editor;

    public UpdateAttendanceRiskThresholdSettingService(AttendanceRiskThresholdSettingEditor editor) {
        this.editor = editor;
    }

    @Override
    public AttendanceRiskThresholdSettingResponse updateAttendanceRiskThresholdSetting(Percentage nearLimitPercent) {
        return editor.change(nearLimitPercent);
    }
}
