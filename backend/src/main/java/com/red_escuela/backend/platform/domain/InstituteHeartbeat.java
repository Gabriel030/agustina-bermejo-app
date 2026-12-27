package com.red_escuela.backend.platform.domain;

import java.util.List;

public record InstituteHeartbeat(
        String appVersion,
        List<ReportedModule> modules,
        List<FeatureChangeOutcome> results,
        List<ReportedAdmin> admins,
        List<AdminCommandOutcome> adminResults,
        List<BrandingCommandOutcome> brandingOutcomes,
        Integer intervalSeconds,
        InstanceMetricsReport metrics) {

    public InstituteHeartbeat {
        modules = List.copyOf(modules);
        results = results == null ? List.of() : List.copyOf(results);
        admins = admins == null ? List.of() : List.copyOf(admins);
        adminResults = adminResults == null ? List.of() : List.copyOf(adminResults);
        brandingOutcomes = brandingOutcomes == null ? List.of() : List.copyOf(brandingOutcomes);
    }

    public InstituteHeartbeat(
            String appVersion,
            List<ReportedModule> modules,
            List<FeatureChangeOutcome> results,
            List<ReportedAdmin> admins,
            List<AdminCommandOutcome> adminResults,
            Integer intervalSeconds,
            InstanceMetricsReport metrics) {
        this(appVersion, modules, results, admins, adminResults, List.of(), intervalSeconds, metrics);
    }

    public InstituteHeartbeat(String appVersion, List<ReportedModule> modules, List<FeatureChangeOutcome> results) {
        this(appVersion, modules, results, List.of(), List.of(), List.of(), null, null);
    }
}
