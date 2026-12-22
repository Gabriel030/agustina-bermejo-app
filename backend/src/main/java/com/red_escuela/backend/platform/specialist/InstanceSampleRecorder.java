package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstanceMetricsReport;
import com.red_escuela.backend.platform.entity.PlatformInstanceSample;
import com.red_escuela.backend.platform.repository.PlatformInstanceSampleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InstanceSampleRecorder {

    private final PlatformInstanceSampleRepository sampleRepository;

    public InstanceSampleRecorder(PlatformInstanceSampleRepository sampleRepository) {
        this.sampleRepository = sampleRepository;
    }

    @Transactional
    public void recordSampleOnce(Long instituteId, String appVersion, InstanceMetricsReport report) {
        boolean alreadyRecorded = sampleRepository.existsByInstituteIdAndSampledAt(instituteId, report.sampledAt());
        if (alreadyRecorded) {
            return;
        }
        sampleRepository.save(PlatformInstanceSample.fromReport(instituteId, appVersion, report));
    }
}
