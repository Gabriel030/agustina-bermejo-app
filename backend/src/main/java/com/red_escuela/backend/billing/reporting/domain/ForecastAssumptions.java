package com.red_escuela.backend.billing.reporting.domain;

import com.red_escuela.backend.shared.domain.Percentage;

import java.math.BigDecimal;
import java.util.Objects;

public record ForecastAssumptions(Percentage moraPercent, Percentage dropPercent, boolean scheduledIncreases) {

    public ForecastAssumptions {
        Objects.requireNonNull(moraPercent, "moraPercent");
        Objects.requireNonNull(dropPercent, "dropPercent");
    }

    public static ForecastAssumptions ofPoints(BigDecimal moraPoints, BigDecimal dropPoints, boolean scheduledIncreases) {
        return new ForecastAssumptions(Percentage.ofPoints(moraPoints), Percentage.ofPoints(dropPoints), scheduledIncreases);
    }

    public boolean ceiling() {
        return moraPercent.fraction().signum() == 0 && dropPercent.fraction().signum() == 0;
    }

    public BigDecimal retentionFactorAt(int monthIndex) {
        BigDecimal monthlyRetention = BigDecimal.ONE.subtract(dropPercent.fraction());
        return BigDecimal.ONE.subtract(moraPercent.fraction()).multiply(monthlyRetention.pow(monthIndex));
    }
}
