package com.red_escuela.backend.platform.domain;

import java.time.LocalDateTime;

public record InstanceMetricsQuery(Long instituteId, MetricKind kind, MetricsInterval interval) {

    public static InstanceMetricsQuery of(Long instituteId, String metricName, LocalDateTime from, LocalDateTime to, Integer stepSeconds) {
        MetricKind kind = MetricKind.parse(metricName);
        MetricsInterval interval = stepSeconds == null
                ? MetricsInterval.withDefaultStep(from, to)
                : MetricsInterval.of(from, to, stepSeconds);
        return new InstanceMetricsQuery(instituteId, kind, interval);
    }
}
