package com.red_escuela.backend.platform.domain;

import java.math.BigDecimal;

public record HealthBand(BigDecimal warning, BigDecimal critical) {

    public static HealthBand of(double warning, double critical) {
        return new HealthBand(BigDecimal.valueOf(warning), BigDecimal.valueOf(critical));
    }

    public HealthState whenAbove(BigDecimal value) {
        if (value.compareTo(critical) > 0) {
            return HealthState.CRITICAL;
        }
        if (value.compareTo(warning) > 0) {
            return HealthState.WARNING;
        }
        return HealthState.OK;
    }

    public HealthState whenAtLeast(BigDecimal value) {
        if (value.compareTo(critical) >= 0) {
            return HealthState.CRITICAL;
        }
        if (value.compareTo(warning) >= 0) {
            return HealthState.WARNING;
        }
        return HealthState.OK;
    }

    public HealthState whenBelow(BigDecimal value) {
        if (value.compareTo(critical) < 0) {
            return HealthState.CRITICAL;
        }
        if (value.compareTo(warning) < 0) {
            return HealthState.WARNING;
        }
        return HealthState.OK;
    }

    public boolean criticalIsReachedBy(BigDecimal value) {
        return value.compareTo(critical) >= 0;
    }
}
