package com.red_escuela.backend.billing.usecase.cohort;

import com.red_escuela.backend.billing.dto.ProgramCohortResponse;

import java.util.List;

public interface ListProgramCohortsForTemplateUseCase {
    List<ProgramCohortResponse.CohortWithCreator> list(Long templateId);
}
