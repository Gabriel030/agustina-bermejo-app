package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstituteOverview;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import com.red_escuela.backend.platform.entity.PlatformInstituteModule;
import com.red_escuela.backend.platform.repository.PlatformInstituteModuleRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class InstituteOverviewReader {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstituteModuleRepository moduleRepository;
    private final InstituteOverviewAssembler overviewAssembler;

    public InstituteOverviewReader(
            PlatformInstituteRepository instituteRepository,
            PlatformInstituteModuleRepository moduleRepository,
            InstituteOverviewAssembler overviewAssembler) {
        this.instituteRepository = instituteRepository;
        this.moduleRepository = moduleRepository;
        this.overviewAssembler = overviewAssembler;
    }

    @Transactional(readOnly = true)
    public List<InstituteOverview> readAll() {
        List<PlatformInstitute> institutes = instituteRepository.findAll(Sort.by("name"));
        Map<Long, List<PlatformInstituteModule>> modulesByInstitute = moduleRepository
                .findByInstituteIdIn(institutes.stream().map(PlatformInstitute::getId).toList()).stream()
                .collect(Collectors.groupingBy(PlatformInstituteModule::getInstituteId));
        return institutes.stream()
                .map(institute -> overviewAssembler.assemble(institute, modulesByInstitute.getOrDefault(institute.getId(), List.of())))
                .toList();
    }
}
