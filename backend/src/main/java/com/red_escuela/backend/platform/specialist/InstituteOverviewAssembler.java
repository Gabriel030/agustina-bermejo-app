package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HealthStatus;
import com.red_escuela.backend.platform.domain.InstituteConnectionPolicy;
import com.red_escuela.backend.platform.domain.InstituteOverview;
import com.red_escuela.backend.platform.domain.PendingFeatureChange;
import com.red_escuela.backend.platform.domain.ReportedModule;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import com.red_escuela.backend.platform.entity.PlatformInstituteFeatureChange;
import com.red_escuela.backend.platform.entity.PlatformInstituteModule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Component
public class InstituteOverviewAssembler {

    private final InstituteConnectionPolicy connectionPolicy;
    private final Clock clock;

    public InstituteOverviewAssembler(
            @Value("${app.platform.panel.offline-after-minutes:15}") long offlineAfterMinutes, Clock clock) {
        this.connectionPolicy = new InstituteConnectionPolicy(Duration.ofMinutes(offlineAfterMinutes));
        this.clock = clock;
    }

    public InstituteOverview assemble(
            PlatformInstitute institute, List<PlatformInstituteModule> modules, List<PlatformInstituteFeatureChange> pendingChanges,
            HealthStatus health, LocalDateTime lastReportAt) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<ReportedModule> reported = modules.stream()
                .sorted(Comparator.comparing(PlatformInstituteModule::getCode))
                .map(module -> new ReportedModule(module.getCode(), module.isEnabled(), module.getMode(), module.getVersion()))
                .toList();
        return new InstituteOverview(
                institute.getId(), institute.getName(), institute.getWebAddress(), institute.getEnvironment(), institute.getHostLabel(),
                institute.getAppVersion(),
                institute.getLastSeenAt(), connectionPolicy.stateOf(institute.getLastSeenAt(), now), health, lastReportAt, reported,
                pendingChanges.stream()
                        .map(change -> new PendingFeatureChange(change.getId(), change.getCode(), change.isEnabled(), change.getRequestedAt()))
                        .toList());
    }
}
