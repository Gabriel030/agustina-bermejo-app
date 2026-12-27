package com.red_escuela.backend.platform.domain;

public record HealthSignal(HealthState level, String reason) {

    public static HealthSignal of(HealthState level, String reason) {
        return new HealthSignal(level, reason);
    }

    public static HealthSignal informative(String reason) {
        return new HealthSignal(HealthState.OK, reason);
    }
}
