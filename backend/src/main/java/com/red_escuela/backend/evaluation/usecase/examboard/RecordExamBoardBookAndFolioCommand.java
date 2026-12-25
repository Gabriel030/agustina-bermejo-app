package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.UpdateExamBoardBookAndFolioRequest;

public record RecordExamBoardBookAndFolioCommand(Long examBoardId, UpdateExamBoardBookAndFolioRequest request) {
}
