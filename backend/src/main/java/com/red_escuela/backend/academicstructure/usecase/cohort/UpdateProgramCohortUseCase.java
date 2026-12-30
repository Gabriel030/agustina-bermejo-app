package com.red_escuela.backend.academicstructure.usecase.cohort;

import com.red_escuela.backend.academicstructure.dto.ProgramTermCohortResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateProgramCohortRequest;

public interface UpdateProgramCohortUseCase {
    ProgramTermCohortResponse update(Long cohortId, UpdateProgramCohortRequest request);
}
