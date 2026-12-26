package com.red_escuela.backend.billing.reporting.dto;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;

public record SaveForecastSnapshotRequest(Currency currency, @Schema(nullable = true) Long programId,
                                          @Schema(nullable = true) Long courseId, Percentage moraPercent, Percentage dropPercent,
                                          Boolean scheduledIncreases) {
}
