package com.red_escuela.backend.reports.usecase.regularnotattending;

import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportedFile;

public interface ExportRegularNotAttendingUseCase {

    ExportedFile exportRegularNotAttending(RegularNotAttendingFilter filter, ExportFormat format, boolean includePersonalData);
}
