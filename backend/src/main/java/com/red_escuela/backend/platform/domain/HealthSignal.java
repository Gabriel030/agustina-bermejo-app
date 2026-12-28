package com.red_escuela.backend.platform.domain;

public record HealthSignal(HealthArea area, HealthState level, String reason) {

    public static HealthSignal of(HealthArea area, HealthState level, String reason) {
        return new HealthSignal(area, level, reason);
    }

    public static HealthSignal informative(HealthArea area, String reason) {
        return new HealthSignal(area, HealthState.OK, reason);
    }
}
