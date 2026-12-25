package com.red_escuela.backend.evaluation.usecase.graderounding;

import com.red_escuela.backend.evaluation.dto.GradeRoundingOverviewResponse;

public interface GetInstituteGradeRoundingUseCase {
    GradeRoundingOverviewResponse get(Integer year);
}
