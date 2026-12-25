package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Currency;

import java.math.BigDecimal;
import java.time.YearMonth;

public record ForecastRequest(YearMonth from, Integer months, Currency currency, Long programId, Long courseId, BigDecimal moraPercent,
                              BigDecimal dropPercent, Boolean scheduledIncreases, BigDecimal dropPercentYear, BigDecimal increasePercent,
                              YearMonth increaseFrom) {

    public ForecastRequest(YearMonth from, Integer months, Currency currency, Long programId, Long courseId, BigDecimal moraPercent,
                           BigDecimal dropPercent, Boolean scheduledIncreases) {
        this(from, months, currency, programId, courseId, moraPercent, dropPercent, scheduledIncreases, null, null, null);
    }
}
