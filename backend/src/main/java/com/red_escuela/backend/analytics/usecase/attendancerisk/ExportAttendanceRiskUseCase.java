package com.red_escuela.backend.analytics.usecase.attendancerisk;

import com.red_escuela.backend.shared.export.ExportedFile;

public interface ExportAttendanceRiskUseCase {
    ExportedFile export(ExportAttendanceRiskCommand command);
}
