package com.red_escuela.backend.platform.domain;

import java.util.List;

public record InstituteHeartbeat(
        String appVersion,
        List<ReportedModule> modules,
        List<FeatureChangeOutcome> results,
        Integer intervalSeconds,
        InstanceMetricsReport metrics) {

    public InstituteHeartbeat {
        modules = List.copyOf(modules);
        results = results == null ? List.of() : List.copyOf(results);
    }

    public InstituteHeartbeat(String appVersion, List<ReportedModule> modules, List<FeatureChangeOutcome> results) {
        this(appVersion, modules, results, null, null);
    }
}
