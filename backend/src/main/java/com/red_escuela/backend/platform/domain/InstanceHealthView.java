package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.shared.domain.Percentage;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public record InstanceHealthView(
        HealthState state,
        LocalDateTime since,
        LocalDateTime evaluatedAt,
        List<String> reasons,
        List<HealthAreaAssessment> areas,
        InstanceLastReportView lastReport,
        List<HealthEvent> recentEvents,
        Optional<Percentage> availability7d,
        Optional<Percentage> availability30d) {

    public InstanceHealthView {
        reasons = List.copyOf(reasons);
        areas = List.copyOf(areas);
        recentEvents = List.copyOf(recentEvents);
    }
}
