package com.red_escuela.backend.academicstructure.usecase.cohort;

import com.red_escuela.backend.academicstructure.dto.ProgramTermCohortResponse;
import com.red_escuela.backend.academicstructure.service.ProgramCohortActivation;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class DeactivateProgramCohortService implements DeactivateProgramCohortUseCase {

    private final ProgramCohortActivation cohortActivation;

    public DeactivateProgramCohortService(ProgramCohortActivation cohortActivation) {
        this.cohortActivation = cohortActivation;
    }

    @Override
    public ProgramTermCohortResponse deactivate(Long cohortId) {
        return ProgramTermCohortResponse.from(cohortActivation.deactivate(cohortId));
    }
}
