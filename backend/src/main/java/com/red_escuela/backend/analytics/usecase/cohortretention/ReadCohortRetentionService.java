package com.red_escuela.backend.analytics.usecase.cohortretention;

import com.red_escuela.backend.analytics.dto.CohortRetentionResponse;
import com.red_escuela.backend.analytics.specialist.CohortRetentionLister;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReadCohortRetentionService implements ReadCohortRetentionUseCase {

    private final CohortRetentionLister cohortRetentionLister;

    public ReadCohortRetentionService(CohortRetentionLister cohortRetentionLister) {
        this.cohortRetentionLister = cohortRetentionLister;
    }

    @Override
    public CohortRetentionResponse read(ReadCohortRetentionCommand command) {
        return cohortRetentionLister.list(command.programId());
    }
}
