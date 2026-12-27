package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HealthAreaAssessment;
import com.red_escuela.backend.platform.domain.HealthEvent;
import com.red_escuela.backend.platform.domain.HealthReadings;
import com.red_escuela.backend.platform.domain.HealthState;
import com.red_escuela.backend.platform.domain.HealthStatus;
import com.red_escuela.backend.platform.domain.InstanceAvailability;
import com.red_escuela.backend.platform.domain.InstanceHealthAssessor;
import com.red_escuela.backend.platform.domain.InstanceHealthView;
import com.red_escuela.backend.platform.domain.InstanceLastReportView;
import com.red_escuela.backend.platform.entity.PlatformInstanceHealth;
import com.red_escuela.backend.platform.entity.PlatformInstanceHealthEvent;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.repository.PlatformInstanceHealthEventRepository;
import com.red_escuela.backend.platform.repository.PlatformInstanceHealthRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import com.red_escuela.backend.shared.domain.Percentage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class InstanceHealthReader {

    private static final int SHORT_AVAILABILITY_DAYS = 7;
    private static final int LONG_AVAILABILITY_DAYS = 30;

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstanceHealthRepository healthRepository;
    private final PlatformInstanceHealthEventRepository eventRepository;
    private final InstanceLastReportReader lastReportReader;
    private final HealthReadingsReader readingsReader;
    private final HealthSettings settings;
    private final Clock clock;

    public InstanceHealthReader(
            PlatformInstituteRepository instituteRepository,
            PlatformInstanceHealthRepository healthRepository,
            PlatformInstanceHealthEventRepository eventRepository,
            InstanceLastReportReader lastReportReader,
            HealthReadingsReader readingsReader,
            HealthSettings settings,
            Clock clock) {
        this.instituteRepository = instituteRepository;
        this.healthRepository = healthRepository;
        this.eventRepository = eventRepository;
        this.lastReportReader = lastReportReader;
        this.readingsReader = readingsReader;
        this.settings = settings;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public InstanceHealthView read(Long instituteId) {
        PlatformInstitute institute = instituteRepository.findById(instituteId)
                .orElseThrow(() -> new InstituteNotFoundException(instituteId));
        LocalDateTime now = LocalDateTime.now(clock);
        Optional<PlatformInstanceHealth> stored = healthRepository.findById(instituteId);
        HealthStatus status = stored.map(PlatformInstanceHealth::status).orElseGet(() -> HealthStatus.neverReported(institute.getCreatedAt()));
        LocalDateTime evaluatedAt = stored.map(PlatformInstanceHealth::getEvaluatedAt).orElse(now);
        InstanceLastReportView lastReport = lastReportReader.read(instituteId);
        List<HealthAreaAssessment> areas = areasOf(institute, now);
        return new InstanceHealthView(
                status.state(), status.since(), evaluatedAt, status.reasons(), areas, lastReport,
                recentEventsOf(instituteId),
                availability(instituteId, now, SHORT_AVAILABILITY_DAYS),
                availability(instituteId, now, LONG_AVAILABILITY_DAYS));
    }

    private List<HealthAreaAssessment> areasOf(PlatformInstitute institute, LocalDateTime now) {
        InstanceHealthAssessor assessor = new InstanceHealthAssessor(settings.thresholds());
        HealthReadings readings = readingsReader.read(institute.getId());
        return assessor.assess(institute.getLastSeenAt(), institute.getReportIntervalSeconds(), readings, now).areas();
    }

    private List<HealthEvent> recentEventsOf(Long instituteId) {
        return eventRepository.findTop10ByInstituteIdOrderByAtDescIdDesc(instituteId).stream()
                .map(PlatformInstanceHealthEvent::toEvent)
                .toList();
    }

    private Optional<Percentage> availability(Long instituteId, LocalDateTime now, int days) {
        LocalDateTime from = now.minusDays(days);
        HealthState stateAtStart = eventRepository.findFirstByInstituteIdAndAtLessThanOrderByAtDescIdDesc(instituteId, from)
                .map(PlatformInstanceHealthEvent::getToState)
                .orElse(null);
        List<HealthEvent> events = eventRepository.findByInstituteIdAndAtGreaterThanEqualOrderByAtAscIdAsc(instituteId, from).stream()
                .map(PlatformInstanceHealthEvent::toEvent)
                .toList();
        return InstanceAvailability.over(stateAtStart, events, from, now);
    }
}
