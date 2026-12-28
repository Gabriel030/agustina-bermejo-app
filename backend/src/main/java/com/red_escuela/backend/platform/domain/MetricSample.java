package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.shared.domain.Percentage;
import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record MetricSample(
        LocalDateTime at,
        int weight,
        Long requests,
        Long clientErrors,
        Long serverErrors,
        Integer latencyP95Ms,
        Percentage hostCpu,
        Percentage memoryUsed,
        Percentage diskUsed,
        Percentage heapUsed,
        Integer poolActive,
        Long dbSizeBytes,
        Integer dbConnections) {
}
