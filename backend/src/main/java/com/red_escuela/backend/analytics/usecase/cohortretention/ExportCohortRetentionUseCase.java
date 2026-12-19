package com.red_escuela.backend.analytics.usecase.cohortretention;

import com.red_escuela.backend.shared.export.ExportedFile;

public interface ExportCohortRetentionUseCase {
    ExportedFile export(ExportCohortRetentionCommand command);
}
