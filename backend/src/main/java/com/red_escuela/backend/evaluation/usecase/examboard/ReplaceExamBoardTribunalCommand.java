package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ReplaceExamBoardTribunalRequest;

public record ReplaceExamBoardTribunalCommand(Long examBoardId, ReplaceExamBoardTribunalRequest request) {
}
