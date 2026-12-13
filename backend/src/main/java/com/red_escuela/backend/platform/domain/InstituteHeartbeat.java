package com.red_escuela.backend.platform.domain;

import java.util.List;

public record InstituteHeartbeat(String appVersion, List<ReportedModule> modules) {

    public InstituteHeartbeat {
        modules = List.copyOf(modules);
    }
}
