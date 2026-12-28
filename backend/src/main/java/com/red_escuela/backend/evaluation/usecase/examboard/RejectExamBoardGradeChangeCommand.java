package com.red_escuela.backend.evaluation.usecase.examboard;

public record RejectExamBoardGradeChangeCommand(Long examBoardId, Long changeId, String reason) {
}
