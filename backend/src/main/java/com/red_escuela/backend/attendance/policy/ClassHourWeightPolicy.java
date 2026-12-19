package com.red_escuela.backend.attendance.policy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalTime;
import java.util.Optional;

public class ClassHourWeightPolicy {

    private static final int SCALE = 2;
    private static final BigDecimal UNSCHEDULED_WEIGHT = BigDecimal.ONE.setScale(SCALE);

    public Optional<BigDecimal> weightOf(LocalTime startTime, LocalTime endTime, int classHourMinutes) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            return Optional.empty();
        }
        long minutes = Duration.between(startTime, endTime).toMinutes();
        return Optional.of(BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(classHourMinutes), SCALE, RoundingMode.HALF_UP));
    }

    public BigDecimal unscheduledWeight() {
        return UNSCHEDULED_WEIGHT;
    }
}
