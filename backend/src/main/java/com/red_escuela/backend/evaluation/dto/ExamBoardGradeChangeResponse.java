package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChange;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChangeStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeField;
import com.red_escuela.backend.shared.domain.Grade;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ExamBoardGradeChangeResponse(
        Long id,
        Long registrationId,
        String studentName,
        ExamBoardGradeField field,
        @Schema(implementation = BigDecimal.class, nullable = true) Grade previousScore,
        @Schema(implementation = BigDecimal.class, nullable = true) Grade newScore,
        ExamBoardGradeChangeStatus status,
        @Schema(nullable = true) String reason,
        Long actorPersonId,
        @Schema(nullable = true) String actorName,
        LocalDateTime changedAt,
        @Schema(nullable = true) Long resolvedByPersonId,
        @Schema(nullable = true) String resolvedByName,
        @Schema(nullable = true) LocalDateTime resolvedAt,
        @Schema(nullable = true) String resolutionReason) {

    public static ExamBoardGradeChangeResponse of(ExamBoardGradeChange change, String studentName, String actorName,
                                                  String resolvedByName) {
        return new ExamBoardGradeChangeResponse(change.getId(), change.getRegistrationId(), studentName, change.getField(),
                change.getPreviousScore(), change.getNewScore(), change.getStatus(), change.getReason(),
                change.getActorPersonId(), actorName, change.getChangedAt(), change.getResolvedByPersonId(), resolvedByName,
                change.getResolvedAt(), change.getResolutionReason());
    }
}
