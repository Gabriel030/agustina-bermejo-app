package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.ExamBoardManualRegistrationCheck;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateManualExamBoardRegistrationRequest(
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long programSectionEnrollmentId,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long courseSectionEnrollmentId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @Size(max = 500) String reason,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Set<ExamBoardManualRegistrationCheck> skippedChecks) {

    public Set<ExamBoardManualRegistrationCheck> skippedChecksOrEmpty() {
        return skippedChecks == null ? Set.of() : skippedChecks;
    }
}
