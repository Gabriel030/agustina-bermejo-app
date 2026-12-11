package com.red_escuela.backend.enrollment.usecase.programenrollmentapplication;

import com.red_escuela.backend.shared.export.ExportedFile;

public interface ExportProgramEnrollmentApplicationsUseCase {
    ExportedFile exportApplications(ExportProgramEnrollmentApplicationsCommand command);
}
