package com.red_escuela.backend.analytics.dto;

import com.red_escuela.backend.shared.domain.Percentage;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

public record CohortRetentionItemResponse(long cohortId, String cohortCode, long programId, String programName, long enrolled,
                                          long active, long graduated, long droppedOut, long otherWithdrawn,
                                          @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @JsonInclude(JsonInclude.Include.NON_NULL) Percentage retentionPercent) {
}
