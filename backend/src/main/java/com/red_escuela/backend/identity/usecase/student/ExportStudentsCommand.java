package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.specialist.StudentSearchFilters;
import com.red_escuela.backend.shared.export.ExportFormat;

public record ExportStudentsCommand(StudentSearchFilters filters, ExportFormat format, boolean includePersonalData) {
}
