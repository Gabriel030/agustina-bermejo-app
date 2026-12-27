package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.HealthArea;
import com.red_escuela.backend.platform.domain.HealthAreaAssessment;
import com.red_escuela.backend.platform.domain.HealthEvent;
import com.red_escuela.backend.platform.domain.HealthState;
import com.red_escuela.backend.platform.domain.InstanceHealthView;
import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.lang.Nullable;

import java.time.LocalDateTime;
import java.util.List;

public record InstanceHealthResponse(
        HealthState state,
        LocalDateTime since,
        LocalDateTime evaluatedAt,
        List<String> reasons,
        List<HealthAreaResponse> areas,
        InstanceLastReportResponse lastReport,
        List<EventResponse> recentEvents,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) @Nullable Percentage availability7dPercent,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) @Nullable Percentage availability30dPercent) {

    public record HealthAreaResponse(HealthArea area, HealthState state, List<String> reasons) {
    }

    public record EventResponse(@Nullable HealthState fromState, HealthState toState, LocalDateTime at, List<String> reasons) {
    }

    public static InstanceHealthResponse of(InstanceHealthView view) {
        List<HealthAreaResponse> areas = view.areas().stream().map(InstanceHealthResponse::areaOf).toList();
        List<EventResponse> events = view.recentEvents().stream().map(InstanceHealthResponse::eventOf).toList();
        return new InstanceHealthResponse(
                view.state(), view.since(), view.evaluatedAt(), view.reasons(), areas,
                InstanceLastReportResponse.of(view.lastReport()), events,
                view.availability7d().orElse(null), view.availability30d().orElse(null));
    }

    private static HealthAreaResponse areaOf(HealthAreaAssessment assessment) {
        return new HealthAreaResponse(assessment.area(), assessment.state(), assessment.reasons());
    }

    private static EventResponse eventOf(HealthEvent event) {
        return new EventResponse(event.fromState(), event.toState(), event.at(), event.reasons());
    }
}
