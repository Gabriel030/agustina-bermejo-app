package com.red_escuela.backend.attendance.usecase.reinstatement;

import com.red_escuela.backend.attendance.dto.ReinstatementSettingResponse;
import com.red_escuela.backend.attendance.specialist.ReinstatementSettingEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateReinstatementSettingService implements UpdateReinstatementSettingUseCase {
    private final ReinstatementSettingEditor editor;

    public UpdateReinstatementSettingService(ReinstatementSettingEditor editor) {
        this.editor = editor;
    }

    @Override
    public ReinstatementSettingResponse updateReinstatementSetting(Integer maxPerStudentAndCycle) {
        return editor.change(maxPerStudentAndCycle);
    }
}
