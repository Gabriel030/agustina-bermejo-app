package com.red_escuela.backend.evaluation.usecase.graderounding;

import com.red_escuela.backend.evaluation.dto.GradeRoundingOverviewResponse;

public interface GetSubjectGradeRoundingUseCase {
    GradeRoundingOverviewResponse get(Long subjectId, Integer year);
}
