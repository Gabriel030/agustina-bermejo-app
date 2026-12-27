package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HealthAssessment;
import com.red_escuela.backend.platform.domain.HealthReadings;
import com.red_escuela.backend.platform.domain.HealthState;
import com.red_escuela.backend.platform.domain.InstanceHealthAssessor;
import com.red_escuela.backend.platform.domain.InstanceHealthSnapshot;
import com.red_escuela.backend.platform.entity.PlatformInstanceHealth;
import com.red_escuela.backend.platform.entity.PlatformInstanceHealthEvent;
import com.red_escuela.backend.platform.entity.PlatformInstanceSample;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.repository.PlatformInstanceHealthEventRepository;
import com.red_escuela.backend.platform.repository.PlatformInstanceHealthRepository;
import com.red_escuela.backend.platform.repository.PlatformInstanceSampleRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class InstanceHealthKeeper {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstanceSampleRepository sampleRepository;
    private final PlatformInstanceHealthRepository healthRepository;
    private final PlatformInstanceHealthEventRepository eventRepository;
    private final HealthReadingMapper readingMapper;
    private final HealthSettings settings;
    private final Clock clock;

    public InstanceHealthKeeper(
            PlatformInstituteRepository instituteRepository,
            PlatformInstanceSampleRepository sampleRepository,
            PlatformInstanceHealthRepository healthRepository,
            PlatformInstanceHealthEventRepository eventRepository,
            HealthReadingMapper readingMapper,
            HealthSettings settings,
            Clock clock) {
        this.instituteRepository = instituteRepository;
        this.sampleRepository = sampleRepository;
        this.healthRepository = healthRepository;
        this.eventRepository = eventRepository;
        this.readingMapper = readingMapper;
        this.settings = settings;
        this.clock = clock;
    }

    @Transactional
    public InstanceHealthSnapshot reassess(Long instituteId) {
        PlatformInstitute institute = instituteRepository.findByIdForUpdate(instituteId)
                .orElseThrow(() -> new InstituteNotFoundException(instituteId));
        LocalDateTime now = LocalDateTime.now(clock);
        HealthAssessment assessment = assessmentOf(institute, now);
        store(instituteId, assessment, now);
        return new InstanceHealthSnapshot(instituteId, institute.getName(), institute.getEnvironment(), assessment.state(), institute.getLastSeenAt());
    }

    @Transactional
    public List<InstanceHealthSnapshot> reassessAll() {
        return instituteRepository.findAll(Sort.by("id")).stream()
                .map(PlatformInstitute::getId)
                .map(this::reassess)
                .toList();
    }

    private HealthAssessment assessmentOf(PlatformInstitute institute, LocalDateTime now) {
        InstanceHealthAssessor assessor = new InstanceHealthAssessor(settings.thresholds());
        HealthReadings readings = readingsOf(institute.getId());
        return assessor.assess(institute.getLastSeenAt(), institute.getReportIntervalSeconds(), readings, now);
    }

    private HealthReadings readingsOf(Long instituteId) {
        Optional<PlatformInstanceSample> latest = sampleRepository.findFirstByInstituteIdOrderBySampledAtDesc(instituteId);
        if (latest.isEmpty()) {
            return HealthReadings.none();
        }
        LocalDateTime from = latest.get().getSampledAt().minus(settings.getRestartsWindow());
        List<PlatformInstanceSample> samples = sampleRepository.findByInstituteIdAndSampledAtGreaterThanEqualOrderBySampledAtDesc(instituteId, from);
        return new HealthReadings(samples.stream().map(readingMapper::toReading).toList());
    }

    private void store(Long instituteId, HealthAssessment assessment, LocalDateTime now) {
        Optional<PlatformInstanceHealth> current = healthRepository.findById(instituteId);
        if (current.isEmpty()) {
            healthRepository.save(PlatformInstanceHealth.start(instituteId, assessment, now));
            eventRepository.save(PlatformInstanceHealthEvent.record(instituteId, null, assessment, now));
            return;
        }
        PlatformInstanceHealth health = current.get();
        HealthState previous = health.getState();
        boolean stateChanged = health.apply(assessment, now);
        if (stateChanged) {
            eventRepository.save(PlatformInstanceHealthEvent.record(instituteId, previous, assessment, now));
        }
    }
}
