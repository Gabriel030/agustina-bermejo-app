package com.red_escuela.backend.academicstructure.usecase.cohort;

import com.red_escuela.backend.academicstructure.dto.ProgramTermCohortResponse;
import com.red_escuela.backend.academicstructure.service.ProgramCohortActivation;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReactivateProgramCohortService implements ReactivateProgramCohortUseCase {

    private final ProgramCohortActivation cohortActivation;

    public ReactivateProgramCohortService(ProgramCohortActivation cohortActivation) {
        this.cohortActivation = cohortActivation;
    }

    @Override
    public ProgramTermCohortResponse reactivate(Long cohortId) {
        return ProgramTermCohortResponse.from(cohortActivation.reactivate(cohortId));
    }
}
