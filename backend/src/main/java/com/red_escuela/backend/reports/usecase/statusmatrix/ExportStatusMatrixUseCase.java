package com.red_escuela.backend.reports.usecase.statusmatrix;

import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportedFile;

public interface ExportStatusMatrixUseCase {

    ExportedFile exportStatusMatrix(StatusMatrixFilter filter, ExportFormat format, boolean includePersonalData);
}
