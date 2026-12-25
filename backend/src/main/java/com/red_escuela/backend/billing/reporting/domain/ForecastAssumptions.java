package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Percentage;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Objects;
import java.util.Optional;

public record ForecastAssumptions(Percentage moraPercent, Percentage dropPercent, boolean scheduledIncreases, Optional<Percentage> dropPercentYear,
                                  Percentage increasePercent, Optional<YearMonth> increaseFrom) {

    private static final int RETENTION_MONTHS_IN_YEAR = 11;

    public ForecastAssumptions {
        Objects.requireNonNull(moraPercent, "moraPercent");
        Objects.requireNonNull(dropPercent, "dropPercent");
        Objects.requireNonNull(dropPercentYear, "dropPercentYear");
        Objects.requireNonNull(increasePercent, "increasePercent");
        Objects.requireNonNull(increaseFrom, "increaseFrom");
    }

    public ForecastAssumptions(Percentage moraPercent, Percentage dropPercent, boolean scheduledIncreases) {
        this(moraPercent, dropPercent, scheduledIncreases, Optional.empty(), Percentage.ofFraction(BigDecimal.ZERO), Optional.empty());
    }

    public static ForecastAssumptions ofPoints(BigDecimal moraPoints, BigDecimal dropPoints, boolean scheduledIncreases) {
        return new ForecastAssumptions(Percentage.ofPoints(moraPoints), Percentage.ofPoints(dropPoints), scheduledIncreases);
    }

    public ForecastAssumptions withYearlyDrop(Percentage yearlyDrop) {
        return new ForecastAssumptions(moraPercent, monthlyDropEquivalentTo(yearlyDrop), scheduledIncreases, Optional.of(yearlyDrop), increasePercent, increaseFrom);
    }

    public ForecastAssumptions withIncrease(Percentage increase, YearMonth from) {
        return new ForecastAssumptions(moraPercent, dropPercent, scheduledIncreases, dropPercentYear, increase, Optional.of(from));
    }

    public boolean ceiling() {
        return moraPercent.fraction().signum() == 0 && dropPercent.fraction().signum() == 0;
    }

    public BigDecimal retentionFactorAt(int monthIndex) {
        BigDecimal monthlyRetention = BigDecimal.ONE.subtract(dropPercent.fraction());
        return BigDecimal.ONE.subtract(moraPercent.fraction()).multiply(monthlyRetention.pow(monthIndex));
    }

    public BigDecimal increaseFactorAt(YearMonth month) {
        boolean increases = increaseFrom.map(from -> !month.isBefore(from)).orElse(false);
        return increases ? BigDecimal.ONE.add(increasePercent.fraction()) : BigDecimal.ONE;
    }

    private static Percentage monthlyDropEquivalentTo(Percentage yearlyDrop) {
        double yearlyRetention = 1 - yearlyDrop.fraction().doubleValue();
        double monthlyRetention = Math.pow(yearlyRetention, 1.0 / RETENTION_MONTHS_IN_YEAR);
        return Percentage.ofFraction(BigDecimal.valueOf(1 - monthlyRetention));
    }
}
