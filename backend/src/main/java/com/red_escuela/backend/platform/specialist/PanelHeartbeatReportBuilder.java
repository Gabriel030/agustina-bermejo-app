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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
public class PanelHeartbeatReportBuilder {

    private final FeatureSnapshotHolder snapshotHolder;
    private final DirectorAdministrator directorAdministrator;
    private final String appVersion;

    public PanelHeartbeatReportBuilder(
            FeatureSnapshotHolder snapshotHolder, DirectorAdministrator directorAdministrator, @Value("${info.app.version:unknown}") String appVersion) {
        this.snapshotHolder = snapshotHolder;
        this.directorAdministrator = directorAdministrator;
        this.appVersion = appVersion;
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
        return new InstituteHeartbeat(appVersion, modules, results, admins, adminResults, brandingOutcomes, null, null);
    }

    private static ReportedModule reportedModule(FeatureCode code, FeatureState state) {
        return new ReportedModule(code.name(), state.enabled(), state.mode() == null ? null : state.mode().name(), state.version());
    }
}
