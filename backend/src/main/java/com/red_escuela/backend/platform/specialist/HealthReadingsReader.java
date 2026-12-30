package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HealthReadings;
import com.red_escuela.backend.platform.entity.PlatformInstanceSample;
import com.red_escuela.backend.platform.repository.PlatformInstanceSampleRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class HealthReadingsReader {

    private final PlatformInstanceSampleRepository sampleRepository;
    private final HealthReadingMapper readingMapper;
    private final HealthSettings settings;

    public HealthReadingsReader(
            PlatformInstanceSampleRepository sampleRepository,
            HealthReadingMapper readingMapper,
            HealthSettings settings) {
        this.sampleRepository = sampleRepository;
        this.readingMapper = readingMapper;
        this.settings = settings;
    }

    public HealthReadings read(Long instituteId) {
        Optional<PlatformInstanceSample> latest = sampleRepository.findFirstByInstituteIdOrderBySampledAtDesc(instituteId);
        if (latest.isEmpty()) {
            return HealthReadings.none();
        }
        LocalDateTime from = latest.get().getSampledAt().minus(settings.getRestartsWindow());
        List<PlatformInstanceSample> samples = sampleRepository.findByInstituteIdAndSampledAtGreaterThanEqualOrderBySampledAtDesc(instituteId, from);
        return new HealthReadings(samples.stream().map(readingMapper::toReading).toList());
    }
}
