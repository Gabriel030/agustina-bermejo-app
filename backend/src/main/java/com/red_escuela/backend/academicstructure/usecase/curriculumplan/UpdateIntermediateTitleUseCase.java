package com.red_escuela.backend.academicstructure.usecase.curriculumplan;

import com.red_escuela.backend.academicstructure.dto.IntermediateTitleResponse;
import com.red_escuela.backend.academicstructure.dto.SaveIntermediateTitleRequest;

public interface UpdateIntermediateTitleUseCase {
    IntermediateTitleResponse updateIntermediateTitle(Long planId, Long titleId, SaveIntermediateTitleRequest request);
}
