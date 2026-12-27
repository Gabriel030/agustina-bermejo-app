package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstituteHeartbeat;
import com.red_escuela.backend.platform.domain.ReportedModule;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import com.red_escuela.backend.platform.entity.PlatformInstituteModule;
import com.red_escuela.backend.platform.exception.InvalidInstituteCredentialException;
import com.red_escuela.backend.platform.repository.PlatformInstituteModuleRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InstituteHeartbeatRecorder {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstituteModuleRepository moduleRepository;
    private final InstituteFeatureChangeResolver changeResolver;
    private final InstituteAdminRosterRecorder rosterRecorder;
    private final InstituteAdminCommandResolver adminCommandResolver;
    private final InstituteBrandingCommandResolver brandingCommandResolver;
    private final InstanceSampleRecorder sampleRecorder;
    private final InstanceHealthKeeper healthKeeper;
    private final Clock clock;

    public InstituteHeartbeatRecorder(
            PlatformInstituteRepository instituteRepository,
            PlatformInstituteModuleRepository moduleRepository,
            InstituteFeatureChangeResolver changeResolver,
            InstituteAdminRosterRecorder rosterRecorder,
            InstituteAdminCommandResolver adminCommandResolver,
            InstituteBrandingCommandResolver brandingCommandResolver,
            InstanceSampleRecorder sampleRecorder,
            InstanceHealthKeeper healthKeeper,
            Clock clock) {
        this.instituteRepository = instituteRepository;
        this.moduleRepository = moduleRepository;
        this.changeResolver = changeResolver;
        this.rosterRecorder = rosterRecorder;
        this.adminCommandResolver = adminCommandResolver;
        this.brandingCommandResolver = brandingCommandResolver;
        this.sampleRecorder = sampleRecorder;
        this.healthKeeper = healthKeeper;
        this.clock = clock;
    }

    @Transactional
    public void record(Long instituteId, InstituteHeartbeat heartbeat) {
        PlatformInstitute institute = instituteRepository.findByIdForUpdate(instituteId)
                .orElseThrow(InvalidInstituteCredentialException::new);
        LocalDateTime now = LocalDateTime.now(clock);
        institute.recordContact(heartbeat.appVersion(), now);
        institute.recordReportInterval(heartbeat.intervalSeconds());
        Map<String, PlatformInstituteModule> known = new HashMap<>(moduleRepository.findByInstituteId(instituteId).stream()
                .collect(Collectors.toMap(PlatformInstituteModule::getCode, Function.identity())));
        for (ReportedModule reported : heartbeat.modules()) {
            PlatformInstituteModule module = known.get(reported.code());
            if (module == null) {
                moduleRepository.save(PlatformInstituteModule.report(
                        instituteId, reported.code(), reported.enabled(), reported.mode(), reported.version(), now));
            } else {
                module.update(reported.enabled(), reported.mode(), reported.version(), now);
            }
        }
        changeResolver.resolve(instituteId, heartbeat.modules(), heartbeat.results(), now);
        rosterRecorder.record(instituteId, heartbeat.admins(), now);
        adminCommandResolver.resolve(instituteId, heartbeat.adminResults(), now);
        brandingCommandResolver.resolve(instituteId, heartbeat.brandingOutcomes(), now);
        Optional.ofNullable(heartbeat.metrics())
                .ifPresent(metrics -> sampleRecorder.recordSampleOnce(instituteId, heartbeat.appVersion(), metrics));
        healthKeeper.reassess(instituteId);
    }
}
