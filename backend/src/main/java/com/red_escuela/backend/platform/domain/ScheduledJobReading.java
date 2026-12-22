package com.red_escuela.backend.platform.domain;

public record ScheduledJobReading(String job, long lastSuccessEpochSeconds, Long expectedIntervalSeconds) {
}
