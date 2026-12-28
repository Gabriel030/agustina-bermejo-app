package com.red_escuela.backend.evaluation.usecase.graderounding;

import com.red_escuela.backend.evaluation.dto.GradeRoundingOverviewResponse;
import com.red_escuela.backend.evaluation.specialist.GradeRoundingSettingEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetSubjectGradeRoundingService implements GetSubjectGradeRoundingUseCase {

    private final GradeRoundingSettingEditor editor;

    public GetSubjectGradeRoundingService(GradeRoundingSettingEditor editor) {
        this.editor = editor;
    }

    @Override
    public GradeRoundingOverviewResponse get(Long subjectId, Integer year) {
        return editor.readSubject(subjectId, year);
    }
}
