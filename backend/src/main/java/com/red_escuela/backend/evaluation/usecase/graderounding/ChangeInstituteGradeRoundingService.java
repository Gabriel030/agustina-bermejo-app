package com.red_escuela.backend.evaluation.usecase.graderounding;

import com.red_escuela.backend.evaluation.dto.ChangeGradeRoundingRequest;
import com.red_escuela.backend.evaluation.dto.GradeRoundingSettingResponse;
import com.red_escuela.backend.evaluation.specialist.GradeRoundingSettingEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeInstituteGradeRoundingService implements ChangeInstituteGradeRoundingUseCase {

    private final GradeRoundingSettingEditor editor;

    public ChangeInstituteGradeRoundingService(GradeRoundingSettingEditor editor) {
        this.editor = editor;
    }

    @Override
    public GradeRoundingSettingResponse change(int effectiveFromYear, ChangeGradeRoundingRequest request) {
        return editor.changeInstitute(effectiveFromYear, request);
    }
}
