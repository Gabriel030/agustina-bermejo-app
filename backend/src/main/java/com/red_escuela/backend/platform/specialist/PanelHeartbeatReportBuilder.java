package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.FeatureChangeOutcome;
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
    private final PanelMetricsReportBuilder metricsReportBuilder;
    private final String appVersion;
    private final boolean metricsEnabled;
    private final int intervalSeconds;

    public PanelHeartbeatReportBuilder(
            FeatureSnapshotHolder snapshotHolder,
            PanelMetricsReportBuilder metricsReportBuilder,
            @Value("${info.app.version:unknown}") String appVersion,
            @Value("${app.platform.panel-client.metrics.enabled:true}") boolean metricsEnabled,
            @Value("${app.platform.panel-client.poll-interval-seconds:300}") int intervalSeconds) {
        this.snapshotHolder = snapshotHolder;
        this.metricsReportBuilder = metricsReportBuilder;
        this.appVersion = appVersion;
        this.metricsEnabled = metricsEnabled;
        this.intervalSeconds = intervalSeconds;
    }

    public InstituteHeartbeat build(List<FeatureChangeOutcome> results) {
        FeatureSnapshot snapshot = snapshotHolder.current();
        List<ReportedModule> modules = Arrays.stream(FeatureCode.values())
                .map(code -> reportedModule(code, snapshot.stateOf(code)))
                .toList();
        if (!metricsEnabled) {
            return new InstituteHeartbeat(appVersion, modules, results);
        }
        return new InstituteHeartbeat(appVersion, modules, results, intervalSeconds, metricsOrNull());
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
