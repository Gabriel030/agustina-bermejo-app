package com.red_escuela.backend.academicstructure.usecase.cohort;

import com.red_escuela.backend.academicstructure.dto.ProgramCohortCatalogResponse;

import java.util.List;

public interface ListProgramCohortsForProgramUseCase {
    List<ProgramCohortCatalogResponse> list(Long programId);
}
