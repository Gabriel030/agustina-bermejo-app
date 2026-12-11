package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.shared.export.ExportedFile;

public interface ExportProspectsUseCase {
    ExportedFile exportProspects(ExportProspectsCommand command);
}
