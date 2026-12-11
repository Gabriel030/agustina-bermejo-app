package com.red_escuela.backend.enrollment.usecase.programenrollmentapplication;

import com.red_escuela.backend.shared.export.ExportFormat;

public record ExportProgramEnrollmentApplicationsCommand(boolean pending, String status, String search,
                                                         ExportFormat format, boolean includePersonalData) {
}
