package com.red_escuela.backend.evaluation.usecase.graderounding;

import com.red_escuela.backend.evaluation.dto.ChangeGradeRoundingRequest;
import com.red_escuela.backend.evaluation.dto.GradeRoundingSettingResponse;

public interface ChangeSubjectGradeRoundingUseCase {
    GradeRoundingSettingResponse change(Long subjectId, int effectiveFromYear, ChangeGradeRoundingRequest request);
}
