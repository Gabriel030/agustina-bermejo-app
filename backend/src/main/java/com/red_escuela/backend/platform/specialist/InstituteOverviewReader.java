package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HealthStatus;
import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import com.red_escuela.backend.platform.domain.InstituteOverview;
import com.red_escuela.backend.platform.domain.InstituteFeatureChangeStatus;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import com.red_escuela.backend.platform.entity.PlatformInstituteFeatureChange;
import com.red_escuela.backend.platform.entity.PlatformInstituteModule;
import com.red_escuela.backend.platform.repository.PlatformInstituteFeatureChangeRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteModuleRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class InstituteOverviewReader {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstituteModuleRepository moduleRepository;
    private final PlatformInstituteFeatureChangeRepository changeRepository;
    private final InstituteOverviewAssembler overviewAssembler;
    private final InstituteHealthStatusReader statusReader;

    public InstituteOverviewReader(
            PlatformInstituteRepository instituteRepository,
            PlatformInstituteModuleRepository moduleRepository,
            PlatformInstituteFeatureChangeRepository changeRepository,
            InstituteOverviewAssembler overviewAssembler,
            InstituteHealthStatusReader statusReader) {
        this.instituteRepository = instituteRepository;
        this.moduleRepository = moduleRepository;
        this.changeRepository = changeRepository;
        this.overviewAssembler = overviewAssembler;
        this.statusReader = statusReader;
    }

    @Transactional(readOnly = true)
    public List<InstituteOverview> readAll() {
        return assembleAll(instituteRepository.findAll(Sort.by("name")));
    }

    @Transactional(readOnly = true)
    public List<InstituteOverview> readIn(InstituteEnvironment environment) {
        return assembleAll(instituteRepository.findByEnvironment(environment, Sort.by("name")));
    }

    private List<InstituteOverview> assembleAll(List<PlatformInstitute> institutes) {
        List<Long> instituteIds = institutes.stream().map(PlatformInstitute::getId).toList();
        Map<Long, List<PlatformInstituteModule>> modulesByInstitute = moduleRepository.findByInstituteIdIn(instituteIds).stream()
                .collect(Collectors.groupingBy(PlatformInstituteModule::getInstituteId));
        Map<Long, List<PlatformInstituteFeatureChange>> pendingByInstitute = changeRepository
                .findByInstituteIdInAndStatusOrderByIdAsc(instituteIds, InstituteFeatureChangeStatus.PENDING).stream()
                .collect(Collectors.groupingBy(PlatformInstituteFeatureChange::getInstituteId));
        Map<Long, HealthStatus> statuses = statusReader.statusesOf(institutes);
        Map<Long, LocalDateTime> lastReports = statusReader.lastReportTimesOf(institutes);
        return institutes.stream()
                .map(institute -> overviewAssembler.assemble(
                        institute, modulesByInstitute.getOrDefault(institute.getId(), List.of()), pendingByInstitute.getOrDefault(institute.getId(), List.of()),
                        statuses.get(institute.getId()), lastReports.get(institute.getId())))
                .toList();
    }
}
