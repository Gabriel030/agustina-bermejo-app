package com.red_escuela.backend.evaluation.usecase.graderounding;

import com.red_escuela.backend.evaluation.dto.GradeRoundingOverviewResponse;
import com.red_escuela.backend.evaluation.specialist.GradeRoundingSettingEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetInstituteGradeRoundingService implements GetInstituteGradeRoundingUseCase {

    private final GradeRoundingSettingEditor editor;

    public GetInstituteGradeRoundingService(GradeRoundingSettingEditor editor) {
        this.editor = editor;
    }

    @Override
    public GradeRoundingOverviewResponse get(Integer year) {
        return editor.readInstitute(year);
    }
}
