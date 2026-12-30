package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.ExamBoardManualRegistrationCheck;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

public record ExamBoardManualRegistrationResponse(
        String reason,
        List<ExamBoardManualRegistrationCheck> skippedChecks,
        @Schema(nullable = true) Long actorPersonId,
        @Schema(nullable = true) String actorName,
        LocalDateTime registeredAt) {
}
