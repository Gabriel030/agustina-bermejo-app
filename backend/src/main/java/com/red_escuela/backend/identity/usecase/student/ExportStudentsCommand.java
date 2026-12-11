package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.export.ExportFormat;

public record ExportStudentsCommand(StatusType status, String onboardingStatus, String search, String cohort,
                                    boolean withoutCohort, ExportFormat format,
                                    boolean includePersonalData) {
}
