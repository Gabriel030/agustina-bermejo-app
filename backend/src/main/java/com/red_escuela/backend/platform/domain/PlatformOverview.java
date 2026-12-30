package com.red_escuela.backend.platform.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record PlatformOverview(
        InstituteEnvironment environment,
        Map<HealthState, Long> countsByState,
        List<AttentionItem> attention) {

    public PlatformOverview {
        countsByState = Map.copyOf(countsByState);
        attention = List.copyOf(attention);
    }

    public record AttentionItem(
            Long instituteId,
            String name,
            InstituteEnvironment environment,
            String hostLabel,
            HealthStatus health,
            LocalDateTime lastReportAt) {
    }
}
