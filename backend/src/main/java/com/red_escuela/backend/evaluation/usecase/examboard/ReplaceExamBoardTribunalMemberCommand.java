package com.red_escuela.backend.evaluation.usecase.examboard;

public record ReplaceExamBoardTribunalMemberCommand(Long examBoardId, Long instructorId, Long replacementId) {
}
