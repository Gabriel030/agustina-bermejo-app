package com.red_escuela.backend.platform.domain;

import java.time.LocalDateTime;
import java.util.List;

public record InstituteOverview(
        Long id,
        String name,
        String webAddress,
        InstituteEnvironment environment,
        String hostLabel,
        String appVersion,
        LocalDateTime lastSeenAt,
        InstituteConnectionState connectionState,
        HealthStatus health,
        LocalDateTime lastReportAt,
        List<ReportedModule> modules,
        List<PendingFeatureChange> pendingChanges) {

    public InstituteOverview {
        modules = List.copyOf(modules);
        pendingChanges = List.copyOf(pendingChanges);
    }
}
