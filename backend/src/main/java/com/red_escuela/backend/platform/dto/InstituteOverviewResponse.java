package com.red_escuela.backend.platform.dto;

import org.springframework.lang.Nullable;
import com.red_escuela.backend.platform.domain.InstituteConnectionState;
import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import com.red_escuela.backend.platform.domain.InstituteOverview;

import java.time.LocalDateTime;
import java.util.List;

public record InstituteOverviewResponse(
        Long id,
        String name,
        String webAddress,
        InstituteEnvironment environment,
        @Nullable String hostLabel,
        @Nullable String appVersion,
        @Nullable LocalDateTime lastSeenAt,
        InstituteConnectionState connectionState,
        HealthStatusResponse health,
        @Nullable LocalDateTime lastReportAt,
        List<ReportedModuleResponse> modules,
        List<PendingFeatureChangeResponse> pendingChanges) {

    public static InstituteOverviewResponse of(InstituteOverview overview) {
        return new InstituteOverviewResponse(
                overview.id(), overview.name(), overview.webAddress(), overview.environment(), overview.hostLabel(),
                overview.appVersion(), overview.lastSeenAt(),
                overview.connectionState(), HealthStatusResponse.of(overview.health()), overview.lastReportAt(), overview.modules().stream().map(ReportedModuleResponse::of).toList(),
                overview.pendingChanges().stream().map(PendingFeatureChangeResponse::of).toList());
    }
}
