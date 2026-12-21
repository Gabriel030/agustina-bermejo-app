package com.red_escuela.backend.billing.reporting.dto;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Percentage;

public record SaveForecastSnapshotRequest(Currency currency, Long programId, Long courseId, Percentage moraPercent, Percentage dropPercent,
                                          Boolean scheduledIncreases) {
}
