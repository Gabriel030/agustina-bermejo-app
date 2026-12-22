package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.identity.api.DirectorAdministrator;
import com.red_escuela.backend.identity.api.DirectorSummary;
import com.red_escuela.backend.platform.domain.BrandingCommandOutcome;
import com.red_escuela.backend.platform.domain.FeatureChangeOutcome;
import com.red_escuela.backend.platform.domain.ReportedAdmin;
import com.red_escuela.backend.platform.domain.FeatureSnapshot;
import com.red_escuela.backend.platform.domain.FeatureState;
import com.red_escuela.backend.platform.domain.InstanceMetricsReport;
import com.red_escuela.backend.platform.domain.InstituteHeartbeat;
import com.red_escuela.backend.platform.domain.ReportedModule;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.platform.model.FeatureCode;
import com.red_escuela.backend.shared.module.BillingMode;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PanelHeartbeatReportBuilderTest {

    private static final InstanceMetricsReport METRICS = new InstanceMetricsReport(
            LocalDateTime.of(2026, 12, 21, 12, 0, 0), 60, false, null, null, null, null, null);

    private final FeatureSnapshotHolder holder = mock(FeatureSnapshotHolder.class);
    private final DirectorAdministrator directors = mock(DirectorAdministrator.class);
    private final PanelMetricsReportBuilder metricsBuilder = mock(PanelMetricsReportBuilder.class);

    private PanelHeartbeatReportBuilder builder(boolean metricsEnabled) {
        return new PanelHeartbeatReportBuilder(holder, directors, metricsBuilder, "2026.12.1", metricsEnabled, 120);
    }

    @Test
    void reportsTheVersionAndEveryModuleWithItsCurrentState() {
        when(directors.list()).thenReturn(List.of(new DirectorSummary("ana@example.org", "Ana Paz", true)));
        when(holder.current()).thenReturn(new FeatureSnapshot(
                Map.of(FeatureCode.BILLING, FeatureState.billing(BillingMode.MIRROR, 4), FeatureCode.ANALYTICS, new FeatureState(true, null, 2)),
                Instant.parse("2026-12-11T12:00:00Z")));

        InstituteHeartbeat report = builder(true).build(List.of(FeatureChangeOutcome.rejected(9L, "UNKNOWN_FEATURE")), List.of(), List.of(BrandingCommandOutcome.applied(5L)));

        assertThat(report.appVersion()).isEqualTo("2026.12.1");
        assertThat(report.results()).containsExactly(FeatureChangeOutcome.rejected(9L, "UNKNOWN_FEATURE"));
        assertThat(report.brandingOutcomes()).containsExactly(BrandingCommandOutcome.applied(5L));
        assertThat(report.admins()).containsExactly(new ReportedAdmin("ana@example.org", "Ana Paz", true));
        assertThat(report.modules()).hasSize(FeatureCode.values().length);
        assertThat(report.modules()).contains(
                new ReportedModule("BILLING", true, "MIRROR", 4),
                new ReportedModule("ANALYTICS", true, null, 2),
                new ReportedModule("EXTERNAL_BILLING", false, null, 0));
    }

    @Test
    void givenMetricsEnabled_whenTheHeartbeatIsBuilt_thenItCarriesTheReportAndTheConfiguredInterval() {
        when(holder.current()).thenReturn(new FeatureSnapshot(Map.of(), Instant.parse("2026-12-11T12:00:00Z")));
        when(metricsBuilder.build()).thenReturn(METRICS);

        InstituteHeartbeat heartbeat = builder(true).build(List.of(), List.of(), List.of());

        assertThat(heartbeat.metrics()).isEqualTo(METRICS);
        assertThat(heartbeat.intervalSeconds()).isEqualTo(120);
    }

    @Test
    void givenMetricsDisabled_whenTheHeartbeatIsBuilt_thenItGoesWithoutMetricsNorInterval() {
        when(holder.current()).thenReturn(new FeatureSnapshot(Map.of(), Instant.parse("2026-12-11T12:00:00Z")));
        when(metricsBuilder.build()).thenReturn(METRICS);

        InstituteHeartbeat heartbeat = builder(false).build(List.of(), List.of(), List.of());

        assertThat(heartbeat.metrics()).isNull();
        assertThat(heartbeat.intervalSeconds()).isNull();
        assertThat(heartbeat.appVersion()).isEqualTo("2026.12.1");
    }

    @Test
    void givenTheMetricsReportBlowsUp_whenTheHeartbeatIsBuilt_thenItGoesAnywayWithoutMetrics() {
        when(holder.current()).thenReturn(new FeatureSnapshot(Map.of(), Instant.parse("2026-12-11T12:00:00Z")));
        when(metricsBuilder.build()).thenThrow(new IllegalStateException("registry roto"));

        InstituteHeartbeat heartbeat = builder(true).build(List.of(), List.of(), List.of());

        assertThat(heartbeat.metrics()).isNull();
        assertThat(heartbeat.appVersion()).isEqualTo("2026.12.1");
    }
}
