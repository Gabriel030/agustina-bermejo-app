package com.red_escuela.backend.academicstructure.usecase.cohort;

import com.red_escuela.backend.academicstructure.dto.ProgramTermCohortResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateProgramCohortRequest;
import com.red_escuela.backend.academicstructure.service.ProgramCohortEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateProgramCohortService implements UpdateProgramCohortUseCase {

    private final ProgramCohortEditor cohortEditor;

    public UpdateProgramCohortService(ProgramCohortEditor cohortEditor) {
        this.cohortEditor = cohortEditor;
    }

    @Override
    public ProgramTermCohortResponse update(Long cohortId, UpdateProgramCohortRequest request) {
        return ProgramTermCohortResponse.from(cohortEditor.changeDates(cohortId, request));
    }
}
