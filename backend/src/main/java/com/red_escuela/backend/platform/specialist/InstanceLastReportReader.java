package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstanceLastHourSummary;
import com.red_escuela.backend.platform.domain.InstanceLastReport;
import com.red_escuela.backend.platform.domain.InstanceLastReportView;
import com.red_escuela.backend.platform.entity.PlatformInstanceSample;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.repository.PlatformInstanceSampleRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import com.red_escuela.backend.shared.domain.Percentage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class InstanceLastReportReader {

    private static final Duration SUMMARY_WINDOW = Duration.ofMinutes(60);

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstanceSampleRepository sampleRepository;
    private final Clock clock;

    public InstanceLastReportReader(
            PlatformInstituteRepository instituteRepository,
            PlatformInstanceSampleRepository sampleRepository,
            Clock clock) {
        this.instituteRepository = instituteRepository;
        this.sampleRepository = sampleRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public InstanceLastReportView read(Long instituteId) {
        PlatformInstitute institute = instituteRepository.findById(instituteId)
                .orElseThrow(() -> new InstituteNotFoundException(instituteId));
        Optional<PlatformInstanceSample> latestSample = sampleRepository.findFirstByInstituteIdOrderBySampledAtDesc(instituteId);
        if (latestSample.isEmpty()) {
            return InstanceLastReportView.neverReported();
        }
        InstanceLastReport report = reportOf(latestSample.get(), institute);
        InstanceLastHourSummary lastHour = summarizeLastHour(instituteId);
        return InstanceLastReportView.of(report, lastHour);
    }

    private InstanceLastHourSummary summarizeLastHour(Long instituteId) {
        LocalDateTime to = LocalDateTime.now(clock);
        LocalDateTime from = to.minus(SUMMARY_WINDOW);
        List<PlatformInstanceSample> samples = sampleRepository.findByInstituteIdAndSampledAtGreaterThanEqual(instituteId, from);
        return new InstanceLastHourSummary(
                from,
                to,
                samples.size(),
                sumOf(samples.stream().map(PlatformInstanceSample::getRequestsTotal)),
                sumOf(samples.stream().map(PlatformInstanceSample::getRequests4xx)),
                sumOf(samples.stream().map(PlatformInstanceSample::getRequests5xx)),
                maxOf(samples.stream().map(PlatformInstanceSample::getHostCpuPercent)),
                maxOf(samples.stream().map(InstanceLastReportReader::heapUsedPercentOf)));
    }

    private static long sumOf(Stream<Integer> counts) {
        return counts.filter(Objects::nonNull).mapToLong(Integer::longValue).sum();
    }

    private static Percentage maxOf(Stream<Percentage> percentages) {
        return percentages.filter(Objects::nonNull).max(Comparator.comparing(Percentage::fraction)).orElse(null);
    }

    private static Percentage heapUsedPercentOf(PlatformInstanceSample sample) {
        Long used = sample.getJvmHeapUsedBytes();
        Long max = sample.getJvmHeapMaxBytes();
        if (used == null || max == null) {
            return null;
        }
        return Percentage.ratio(used, max).orElse(null);
    }

    private static InstanceLastReport reportOf(PlatformInstanceSample sample, PlatformInstitute institute) {
        return new InstanceLastReport(
                sample.getSampledAt(),
                institute.getLastSeenAt(),
                institute.getReportIntervalSeconds(),
                sample.getWindowSeconds(),
                sample.isPartial(),
                sample.getAppVersion(),
                hostOf(sample),
                jvmOf(sample),
                httpOf(sample),
                databaseOf(sample),
                appOf(sample));
    }

    private static InstanceLastReport.Host hostOf(PlatformInstanceSample sample) {
        return new InstanceLastReport.Host(
                sample.getHostCpuPercent(),
                sample.getHostLoad1(),
                sample.getHostMemTotalBytes(),
                sample.getHostMemAvailableBytes(),
                sample.getHostDiskTotalBytes(),
                sample.getHostDiskFreeBytes(),
                sample.getHostUptimeSeconds());
    }

    private static InstanceLastReport.Jvm jvmOf(PlatformInstanceSample sample) {
        return new InstanceLastReport.Jvm(
                sample.getJvmHeapUsedBytes(),
                sample.getJvmHeapMaxBytes(),
                sample.getProcessCpuPercent(),
                sample.getProcessUptimeSeconds());
    }

    private static InstanceLastReport.Http httpOf(PlatformInstanceSample sample) {
        return new InstanceLastReport.Http(
                sample.getRequestsTotal(),
                sample.getRequests2xx(),
                sample.getRequests3xx(),
                sample.getRequests4xx(),
                sample.getRequests5xx(),
                sample.getLatencyP50Ms(),
                sample.getLatencyP95Ms(),
                sample.getLatencyP99Ms(),
                Optional.ofNullable(sample.getTopRoutes()).orElse(List.of()),
                Optional.ofNullable(sample.getTopErrorCodes()).orElse(List.of()));
    }

    private static InstanceLastReport.Database databaseOf(PlatformInstanceSample sample) {
        return new InstanceLastReport.Database(
                sample.getPoolActive(),
                sample.getPoolMax(),
                sample.getPoolPending(),
                sample.getDbSizeBytes(),
                sample.getDbConnections(),
                sample.getDbMaxConnections(),
                sample.getDbLongestQueryMs(),
                sample.getBackupLastSuccessAt(),
                sample.getBackupLastRunOk(),
                sample.getLastMigration());
    }

    private static InstanceLastReport.App appOf(PlatformInstanceSample sample) {
        return new InstanceLastReport.App(
                sample.getOutboxOldestSeconds(),
                sample.getDeadLetters(),
                sample.getJobsStale(),
                sample.getJobsStaleCritical(),
                sample.getJobsFailing(),
                sample.getCircuitsOpen());
    }
}
