package com.red_escuela.backend.evaluation.usecase.graderounding;

import com.red_escuela.backend.evaluation.dto.ChangeGradeRoundingRequest;
import com.red_escuela.backend.evaluation.dto.GradeRoundingSettingResponse;
import com.red_escuela.backend.evaluation.specialist.GradeRoundingSettingEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeSubjectGradeRoundingService implements ChangeSubjectGradeRoundingUseCase {

    private final GradeRoundingSettingEditor editor;

    public ChangeSubjectGradeRoundingService(GradeRoundingSettingEditor editor) {
        this.editor = editor;
    }

    @Override
    public GradeRoundingSettingResponse change(Long subjectId, int effectiveFromYear, ChangeGradeRoundingRequest request) {
        return editor.changeSubject(subjectId, effectiveFromYear, request);
    }
}
