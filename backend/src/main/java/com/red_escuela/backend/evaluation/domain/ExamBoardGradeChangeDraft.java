package com.red_escuela.backend.evaluation.domain;

import com.red_escuela.backend.evaluation.entity.ExamBoardGradeField;
import com.red_escuela.backend.shared.domain.Grade;

public record ExamBoardGradeChangeDraft(Long examBoardId, Long registrationId, ExamBoardGradeField field,
                                        Grade previousScore, Grade newScore, String reason, Long actorPersonId,
                                        Long instructorId) {
}
