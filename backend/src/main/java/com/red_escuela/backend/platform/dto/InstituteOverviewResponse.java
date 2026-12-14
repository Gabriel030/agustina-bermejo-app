package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.InstituteConnectionState;
import com.red_escuela.backend.platform.domain.InstituteOverview;

import java.time.LocalDateTime;
import java.util.List;

public record InstituteOverviewResponse(
        Long id,
        String name,
        String webAddress,
        String appVersion,
        LocalDateTime lastSeenAt,
        InstituteConnectionState connectionState,
        List<ReportedModuleResponse> modules,
        List<PendingFeatureChangeResponse> pendingChanges) {

    public static InstituteOverviewResponse of(InstituteOverview overview) {
        return new InstituteOverviewResponse(
                overview.id(), overview.name(), overview.webAddress(), overview.appVersion(), overview.lastSeenAt(),
                overview.connectionState(), overview.modules().stream().map(ReportedModuleResponse::of).toList(),
                overview.pendingChanges().stream().map(PendingFeatureChangeResponse::of).toList());
    }
}
