package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.domain.ExamBoardTribunalChangeType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record ExamBoardTribunalChangeResponse(
        Long id,
        ExamBoardTribunalChangeType type,
        Long instructorId,
        String instructorName,
        @Schema(nullable = true) Long previousInstructorId,
        @Schema(nullable = true) String previousInstructorName,
        @Schema(nullable = true) Long actorPersonId,
        @Schema(nullable = true) String actorName,
        LocalDateTime occurredAt) {
}
