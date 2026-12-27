package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HealthStatus;
import com.red_escuela.backend.platform.entity.PlatformInstanceHealth;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import com.red_escuela.backend.platform.repository.PlatformInstanceHealthRepository;
import com.red_escuela.backend.platform.repository.PlatformInstanceSampleRepository;
import com.red_escuela.backend.platform.repository.PlatformInstanceSampleRepository.LatestSampleTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class InstituteHealthStatusReader {

    private final PlatformInstanceHealthRepository healthRepository;
    private final PlatformInstanceSampleRepository sampleRepository;

    public InstituteHealthStatusReader(PlatformInstanceHealthRepository healthRepository, PlatformInstanceSampleRepository sampleRepository) {
        this.healthRepository = healthRepository;
        this.sampleRepository = sampleRepository;
    }

    @Transactional(readOnly = true)
    public Map<Long, HealthStatus> statusesOf(Collection<PlatformInstitute> institutes) {
        List<Long> instituteIds = institutes.stream().map(PlatformInstitute::getId).toList();
        Map<Long, HealthStatus> stored = healthRepository.findAllById(instituteIds).stream()
                .collect(Collectors.toMap(PlatformInstanceHealth::getInstituteId, PlatformInstanceHealth::status));
        return institutes.stream()
                .collect(Collectors.toMap(PlatformInstitute::getId, institute -> stored.getOrDefault(institute.getId(), HealthStatus.neverReported(institute.getCreatedAt()))));
    }

    @Transactional(readOnly = true)
    public Map<Long, LocalDateTime> lastReportTimesOf(Collection<PlatformInstitute> institutes) {
        List<Long> instituteIds = institutes.stream().map(PlatformInstitute::getId).toList();
        return sampleRepository.findLatestSampleTimes(instituteIds).stream()
                .collect(Collectors.toMap(LatestSampleTime::getInstituteId, LatestSampleTime::getSampledAt));
    }
}
