package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.shared.domain.Percentage;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Builder(toBuilder = true)
public record HealthReading(
        LocalDateTime sampledAt,
        int windowSeconds,
        Percentage hostCpu,
        Percentage memoryAvailable,
        Percentage diskFree,
        Percentage heapUsed,
        Percentage poolUsed,
        Integer poolPending,
        Percentage dbConnectionsUsed,
        Percentage serverErrors,
        Percentage clientErrors,
        BigDecimal requestsPerSecond,
        Integer p95Ms,
        Long longestQueryMs,
        LocalDateTime backupLastSuccessAt,
        Boolean backupLastRunOk,
        Long outboxOldestSeconds,
        Integer deadLetters,
        Integer jobsStale,
        Integer jobsStaleCritical,
        Integer circuitsOpen,
        Long processUptimeSeconds) {
}
