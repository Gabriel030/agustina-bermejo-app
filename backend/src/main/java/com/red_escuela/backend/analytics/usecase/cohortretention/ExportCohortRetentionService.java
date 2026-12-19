package com.red_escuela.backend.analytics.usecase.cohortretention;

import com.red_escuela.backend.analytics.specialist.CohortRetentionExporter;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.export.ExportedFile;

@UseCase
public class ExportCohortRetentionService implements ExportCohortRetentionUseCase {

    private final CohortRetentionExporter cohortRetentionExporter;

    public ExportCohortRetentionService(CohortRetentionExporter cohortRetentionExporter) {
        this.cohortRetentionExporter = cohortRetentionExporter;
    }

    @Override
    public ExportedFile export(ExportCohortRetentionCommand command) {
        return cohortRetentionExporter.export(command.programId());
    }
}
