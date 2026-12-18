package com.red_escuela.backend.analytics.usecase.cohortretention;

import com.red_escuela.backend.analytics.dto.CohortRetentionResponse;

public interface ReadCohortRetentionUseCase {
    CohortRetentionResponse read(ReadCohortRetentionCommand command);
}
