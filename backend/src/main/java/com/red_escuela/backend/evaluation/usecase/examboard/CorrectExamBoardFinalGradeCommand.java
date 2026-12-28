package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.shared.domain.Grade;

public record CorrectExamBoardFinalGradeCommand(Long examBoardId, Long registrationId, Long instructorId, Grade newScore,
                                                String reason) {
}
