package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.identity.api.DirectorAdministrator;
import com.red_escuela.backend.identity.api.DirectorSummary;
import com.red_escuela.backend.platform.domain.BrandingCommandOutcome;
import com.red_escuela.backend.platform.domain.FeatureChangeOutcome;
import com.red_escuela.backend.platform.domain.ReportedAdmin;
import com.red_escuela.backend.platform.domain.FeatureSnapshot;
import com.red_escuela.backend.platform.domain.FeatureState;
import com.red_escuela.backend.platform.domain.InstituteHeartbeat;
import com.red_escuela.backend.platform.domain.ReportedModule;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.platform.model.FeatureCode;
import com.red_escuela.backend.shared.module.BillingMode;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PanelHeartbeatReportBuilderTest {

    @Test
    void reportsTheVersionAndEveryModuleWithItsCurrentState() {
        FeatureSnapshotHolder holder = mock(FeatureSnapshotHolder.class);
        DirectorAdministrator directors = mock(DirectorAdministrator.class);
        when(directors.list()).thenReturn(List.of(new DirectorSummary("ana@example.org", "Ana Paz", true)));
        when(holder.current()).thenReturn(new FeatureSnapshot(
                Map.of(FeatureCode.BILLING, FeatureState.billing(BillingMode.MIRROR, 4), FeatureCode.ANALYTICS, new FeatureState(true, null, 2)),
                Instant.parse("2026-12-11T12:00:00Z")));

        InstituteHeartbeat report = new PanelHeartbeatReportBuilder(holder, directors, "2026.12.1").build(List.of(FeatureChangeOutcome.rejected(9L, "UNKNOWN_FEATURE")), List.of(), List.of(BrandingCommandOutcome.applied(5L)));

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
}
