package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.shared.export.ExportFormat;

public record GenerateExamBoardActaCommand(Long examBoardId, ExportFormat format) {
}
