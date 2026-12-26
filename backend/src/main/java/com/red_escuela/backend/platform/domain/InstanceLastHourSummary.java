package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.shared.domain.Percentage;

import java.time.LocalDateTime;

public record InstanceLastHourSummary(
        LocalDateTime from,
        LocalDateTime to,
        int samples,
        long requestsTotal,
        long requests4xx,
        long requests5xx,
        Percentage maxHostCpuPercent,
        Percentage maxHeapUsedPercent) {
}
