package com.red_escuela.backend.billing.usecase.cohort;

import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.billing.dto.ProgramCohortResponse;


public interface UpdateCohortEntryFeeDiscountUseCase {
    ProgramCohortResponse.CohortWithCreator update(Long cohortId, Percentage discount);
}
