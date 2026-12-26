package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.identity.api.DirectorAdministrator;
import com.red_escuela.backend.platform.domain.AdminCommandOutcome;
import com.red_escuela.backend.platform.domain.BrandingCommandOutcome;
import com.red_escuela.backend.platform.domain.FeatureChangeOutcome;
import com.red_escuela.backend.platform.domain.ReportedAdmin;
import com.red_escuela.backend.platform.domain.FeatureSnapshot;
import com.red_escuela.backend.platform.domain.FeatureState;
import com.red_escuela.backend.platform.domain.InstituteHeartbeat;
import com.red_escuela.backend.platform.domain.ReportedModule;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.platform.model.FeatureCode;
import com.red_escuela.backend.platform.domain.InstanceMetricsReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
public class PanelHeartbeatReportBuilder {

    private static final Logger log = LoggerFactory.getLogger(PanelHeartbeatReportBuilder.class);

    private final FeatureSnapshotHolder snapshotHolder;
    private final DirectorAdministrator directorAdministrator;
    private final PanelMetricsReportBuilder metricsReportBuilder;
    private final String appVersion;
    private final boolean metricsEnabled;
    private final int intervalSeconds;

    public PanelHeartbeatReportBuilder(
            FeatureSnapshotHolder snapshotHolder,
            DirectorAdministrator directorAdministrator,
            PanelMetricsReportBuilder metricsReportBuilder,
            @Value("${info.app.version:unknown}") String appVersion,
            @Value("${app.platform.panel-client.metrics.enabled:true}") boolean metricsEnabled,
            @Value("${app.platform.panel-client.poll-interval-seconds:300}") int intervalSeconds) {
        this.snapshotHolder = snapshotHolder;
        this.directorAdministrator = directorAdministrator;
        this.metricsReportBuilder = metricsReportBuilder;
        this.appVersion = appVersion;
        this.metricsEnabled = metricsEnabled;
        this.intervalSeconds = intervalSeconds;
    }

    public InstituteHeartbeat build(
            List<FeatureChangeOutcome> results, List<AdminCommandOutcome> adminResults, List<BrandingCommandOutcome> brandingOutcomes) {
        FeatureSnapshot snapshot = snapshotHolder.current();
        List<ReportedModule> modules = Arrays.stream(FeatureCode.values())
                .map(code -> reportedModule(code, snapshot.stateOf(code)))
                .toList();
        List<ReportedAdmin> admins = directorAdministrator.list().stream()
                .map(director -> new ReportedAdmin(director.email(), director.fullName(), director.active()))
                .toList();
        if (!metricsEnabled) {
            return new InstituteHeartbeat(appVersion, modules, results, admins, adminResults, brandingOutcomes, null, null);
        }
        return new InstituteHeartbeat(appVersion, modules, results, admins, adminResults, brandingOutcomes, intervalSeconds, metricsOrNull());
    }

    private InstanceMetricsReport metricsOrNull() {
        try {
            return metricsReportBuilder.build();
        } catch (RuntimeException failure) {
            log.warn("No se pudo armar el reporte de métricas, el latido sale sin él: {}", failure.getClass().getSimpleName());
            return null;
        }
    }

    private static ReportedModule reportedModule(FeatureCode code, FeatureState state) {
        return new ReportedModule(code.name(), state.enabled(), state.mode() == null ? null : state.mode().name(), state.version());
    }
}
