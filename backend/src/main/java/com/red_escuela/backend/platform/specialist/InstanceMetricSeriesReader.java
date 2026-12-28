package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HostCapacity;
import com.red_escuela.backend.platform.domain.InstanceMetricsQuery;
import com.red_escuela.backend.platform.domain.MetricKind;
import com.red_escuela.backend.platform.domain.MetricSample;
import com.red_escuela.backend.platform.domain.MetricSeries;
import com.red_escuela.backend.platform.domain.MetricsInterval;
import com.red_escuela.backend.platform.entity.PlatformInstanceSample;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.repository.PlatformInstanceSampleHourlyRepository;
import com.red_escuela.backend.platform.repository.PlatformInstanceSampleRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class InstanceMetricSeriesReader {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstanceSampleRepository sampleRepository;
    private final PlatformInstanceSampleHourlyRepository hourlyRepository;
    private final MetricSampleMapper sampleMapper;
    private final Clock clock;
    private final int rawRetentionDays;

    public InstanceMetricSeriesReader(
            PlatformInstituteRepository instituteRepository,
            PlatformInstanceSampleRepository sampleRepository,
            PlatformInstanceSampleHourlyRepository hourlyRepository,
            MetricSampleMapper sampleMapper,
            Clock clock,
            @Value("${app.platform.panel.raw-retention-days:7}") int rawRetentionDays) {
        this.instituteRepository = instituteRepository;
        this.sampleRepository = sampleRepository;
        this.hourlyRepository = hourlyRepository;
        this.sampleMapper = sampleMapper;
        this.clock = clock;
        this.rawRetentionDays = rawRetentionDays;
    }

    @Transactional(readOnly = true)
    public MetricSeries read(InstanceMetricsQuery query) {
        Long instituteId = query.instituteId();
        if (!instituteRepository.existsById(instituteId)) {
            throw new InstituteNotFoundException(instituteId);
        }
        MetricsInterval interval = query.interval();
        LocalDateTime rawBoundary = rawBoundary();
        List<MetricSample> samples = new ArrayList<>();
        samples.addAll(rawSamples(instituteId, interval, rawBoundary));
        samples.addAll(hourlySamples(instituteId, query.kind(), interval, rawBoundary));
        return MetricSeries.build(query.kind(), interval, samples);
    }

    private LocalDateTime rawBoundary() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS).minusDays(rawRetentionDays);
    }

    private List<MetricSample> rawSamples(Long instituteId, MetricsInterval interval, LocalDateTime rawBoundary) {
        LocalDateTime rawFrom = latest(interval.from(), rawBoundary);
        if (!rawFrom.isBefore(interval.to())) {
            return List.of();
        }
        return sampleRepository.findMetricsBetween(instituteId, rawFrom, interval.to()).stream()
                .map(sampleMapper::fromRaw)
                .toList();
    }

    private List<MetricSample> hourlySamples(Long instituteId, MetricKind kind, MetricsInterval interval, LocalDateTime rawBoundary) {
        if (!kind.summarizedByHour() || !interval.from().isBefore(rawBoundary)) {
            return List.of();
        }
        HostCapacity capacity = hostCapacityOf(instituteId);
        LocalDateTime hourlyTo = earliest(interval.to(), rawBoundary);
        return hourlyRepository.findBetween(instituteId, interval.from(), hourlyTo).stream()
                .map(hourly -> sampleMapper.fromHourly(hourly, capacity))
                .toList();
    }

    private HostCapacity hostCapacityOf(Long instituteId) {
        return sampleRepository.findFirstByInstituteIdOrderBySampledAtDesc(instituteId)
                .map(InstanceMetricSeriesReader::capacityOf)
                .orElseGet(HostCapacity::unknown);
    }

    private static HostCapacity capacityOf(PlatformInstanceSample sample) {
        return new HostCapacity(sample.getHostMemTotalBytes(), sample.getHostDiskTotalBytes());
    }

    private static LocalDateTime latest(LocalDateTime first, LocalDateTime second) {
        return first.isAfter(second) ? first : second;
    }

    private static LocalDateTime earliest(LocalDateTime first, LocalDateTime second) {
        return first.isBefore(second) ? first : second;
    }
}
