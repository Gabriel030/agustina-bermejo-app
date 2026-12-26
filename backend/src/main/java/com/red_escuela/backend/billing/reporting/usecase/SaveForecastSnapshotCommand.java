package com.red_escuela.backend.billing.reporting.usecase;

import com.red_escuela.backend.shared.domain.Currency;

import java.math.BigDecimal;

public record SaveForecastSnapshotCommand(Currency currency, Long programId, Long courseId, BigDecimal moraPercent, BigDecimal dropPercent,
                                          Boolean scheduledIncreases) {
}
