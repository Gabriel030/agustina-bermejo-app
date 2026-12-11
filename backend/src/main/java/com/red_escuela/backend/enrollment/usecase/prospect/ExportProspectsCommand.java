package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.shared.export.ExportFormat;

public record ExportProspectsCommand(String search, ExportFormat format, boolean includePersonalData) {
}
