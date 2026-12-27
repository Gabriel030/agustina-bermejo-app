package com.red_escuela.backend.reports.usecase.studentroster;

import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportedFile;

public interface ExportStudentRosterUseCase {

    ExportedFile exportStudentRoster(StudentRosterFilter filter, ExportFormat format, boolean includePersonalData);
}
