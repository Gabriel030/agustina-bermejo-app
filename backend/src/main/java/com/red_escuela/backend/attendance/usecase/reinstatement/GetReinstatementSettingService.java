package com.red_escuela.backend.attendance.usecase.reinstatement;

import com.red_escuela.backend.attendance.dto.ReinstatementSettingResponse;
import com.red_escuela.backend.attendance.specialist.ReinstatementSettingEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetReinstatementSettingService implements GetReinstatementSettingUseCase {
    private final ReinstatementSettingEditor editor;

    public GetReinstatementSettingService(ReinstatementSettingEditor editor) {
        this.editor = editor;
    }

    @Override
    public ReinstatementSettingResponse getReinstatementSetting() {
        return editor.read();
    }
}
