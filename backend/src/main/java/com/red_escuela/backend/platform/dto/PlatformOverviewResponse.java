package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.HealthState;
import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import com.red_escuela.backend.platform.domain.PlatformOverview;
import org.springframework.lang.Nullable;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record PlatformOverviewResponse(
        InstituteEnvironment environment,
        int total,
        Map<HealthState, Long> counts,
        List<AttentionResponse> attention) {

    public record AttentionResponse(
            Long instituteId,
            String name,
            InstituteEnvironment environment,
            @Nullable String hostLabel,
            HealthStatusResponse health,
            @Nullable LocalDateTime lastReportAt) {
    }

    public static PlatformOverviewResponse of(PlatformOverview overview) {
        Map<HealthState, Long> counts = new LinkedHashMap<>();
        Arrays.stream(HealthState.values()).forEach(state -> counts.put(state, overview.countsByState().getOrDefault(state, 0L)));
        int total = counts.values().stream().mapToInt(Long::intValue).sum();
        List<AttentionResponse> attention = overview.attention().stream().map(PlatformOverviewResponse::attentionOf).toList();
        return new PlatformOverviewResponse(overview.environment(), total, counts, attention);
    }

    private static AttentionResponse attentionOf(PlatformOverview.AttentionItem item) {
        return new AttentionResponse(
                item.instituteId(), item.name(), item.environment(), item.hostLabel(),
                HealthStatusResponse.of(item.health()), item.lastReportAt());
    }
}
