package com.red_escuela.backend.academicstructure.usecase.curriculumplan;

import com.red_escuela.backend.academicstructure.dto.IntermediateTitleResponse;
import com.red_escuela.backend.academicstructure.dto.SaveIntermediateTitleRequest;

public interface CreateIntermediateTitleUseCase {
    IntermediateTitleResponse createIntermediateTitle(Long planId, SaveIntermediateTitleRequest request);
}
