package com.red_escuela.backend.billing.usecase.cohort;

import com.red_escuela.backend.billing.dto.CreateProgramCohortRequest;
import com.red_escuela.backend.billing.dto.ProgramCohortResponse;

public interface CreateProgramCohortUseCase {
    ProgramCohortResponse.CohortWithCreator create(Long templateId, CreateProgramCohortRequest request);
}
