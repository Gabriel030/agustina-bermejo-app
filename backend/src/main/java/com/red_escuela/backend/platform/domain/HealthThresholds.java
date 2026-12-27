package com.red_escuela.backend.platform.domain;

import java.math.BigDecimal;
import java.time.Duration;

public record HealthThresholds(
        Duration offlineAfter,
        int staleFactor,
        Duration defaultInterval,
        HealthBand serverErrorsPercent,
        HealthBand latencyP95Ms,
        BigDecimal clientErrorsWarningPercent,
        BigDecimal clientErrorsMinRequestsPerSecond,
        HealthBand hostCpuPercent,
        HealthBand memoryAvailablePercent,
        HealthBand diskFreePercent,
        HealthBand heapPercent,
        HealthBand poolPercent,
        HealthBand dbConnectionsPercent,
        HealthBand longestQueryMs,
        Duration backupMaxAge,
        HealthBand outboxOldestSeconds,
        HealthBand restartsPerHour,
        Duration shortSustain,
        Duration longSustain,
        Duration circuitOpenFor,
        Duration cpuAverageWindow,
        Duration restartsWindow,
        int missingDataReports) {

    public static HealthThresholds defaults() {
        return new HealthThresholds(
                Duration.ofMinutes(15), 3, Duration.ofSeconds(60),
                HealthBand.of(1, 5), HealthBand.of(1000, 2000),
                BigDecimal.valueOf(25), new BigDecimal("0.1"),
                HealthBand.of(80, 95), HealthBand.of(15, 7), HealthBand.of(25, 15),
                HealthBand.of(85, 95), HealthBand.of(80, 90), HealthBand.of(80, 95),
                HealthBand.of(30000, 60000), Duration.ofHours(13), HealthBand.of(900, 3600), HealthBand.of(2, 4),
                Duration.ofMinutes(5), Duration.ofMinutes(10), Duration.ofMinutes(15),
                Duration.ofMinutes(10), Duration.ofHours(1), 3);
    }
}
