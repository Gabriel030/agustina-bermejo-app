package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.shared.domain.Percentage;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record InstanceLastReport(
        LocalDateTime sampledAt,
        LocalDateTime receivedAt,
        Integer intervalSeconds,
        int windowSeconds,
        boolean partial,
        String appVersion,
        Host host,
        Jvm jvm,
        Http http,
        Database database,
        App app) {

    public record Host(
            Percentage cpuPercent,
            BigDecimal load1,
            Long memTotalBytes,
            Long memAvailableBytes,
            Long diskTotalBytes,
            Long diskFreeBytes,
            Long uptimeSeconds) {
    }

    public record Jvm(Long heapUsedBytes, Long heapMaxBytes, Percentage processCpuPercent, Long uptimeSeconds) {
    }

    public record Http(
            Integer total,
            Integer status2xx,
            Integer status3xx,
            Integer status4xx,
            Integer status5xx,
            Integer p50Ms,
            Integer p95Ms,
            Integer p99Ms,
            List<InstanceMetricsReport.RouteTraffic> topRoutes,
            List<InstanceMetricsReport.ErrorCodeCount> topErrorCodes) {
    }

    public record Database(
            Integer poolActive,
            Integer poolMax,
            Integer poolPending,
            Long sizeBytes,
            Integer connections,
            Integer maxConnections,
            Long longestQueryMs,
            LocalDateTime backupLastSuccessAt,
            Boolean backupLastRunOk,
            Integer lastMigration) {
    }

    public record App(
            Long outboxOldestSeconds,
            Integer deadLetters,
            Integer jobsStale,
            Integer jobsStaleCritical,
            Integer jobsFailing,
            Integer circuitsOpen) {
    }
}
