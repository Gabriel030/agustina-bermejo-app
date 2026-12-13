package com.red_escuela.backend.platform.domain;

import java.time.LocalDateTime;
import java.util.List;

public record InstituteOverview(
        Long id,
        String name,
        String webAddress,
        String appVersion,
        LocalDateTime lastSeenAt,
        InstituteConnectionState connectionState,
        List<ReportedModule> modules) {

    public InstituteOverview {
        modules = List.copyOf(modules);
    }
}
