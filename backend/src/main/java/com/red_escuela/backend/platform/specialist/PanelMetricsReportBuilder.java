package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.BackupStatusSnapshot;
import com.red_escuela.backend.platform.domain.BackupStatusSource;
import com.red_escuela.backend.platform.domain.CpuTicks;
import com.red_escuela.backend.platform.domain.CumulativeCounters;
import com.red_escuela.backend.platform.domain.ErrorCounter;
import com.red_escuela.backend.platform.domain.HttpTrafficSummary;
import com.red_escuela.backend.platform.domain.InstanceMetricsReport;
import com.red_escuela.backend.platform.domain.RequestCounter;
import com.red_escuela.backend.platform.domain.ScheduledJobReading;
import com.red_escuela.backend.platform.domain.ScheduledJobStaleness;
import com.red_escuela.backend.platform.infrastructure.DataDiskReader;
import com.red_escuela.backend.platform.infrastructure.DatabaseVitalsReader;
import com.red_escuela.backend.platform.infrastructure.HostProcFilesReader;
import com.red_escuela.backend.platform.infrastructure.HttpMeterReader;
import com.red_escuela.backend.platform.infrastructure.InstanceMeterReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

@Component
public class PanelMetricsReportBuilder {

    private static final Logger log = LoggerFactory.getLogger(PanelMetricsReportBuilder.class);

    private record Baseline(
            Instant at,
            CpuTicks cpuTicks,
            CumulativeCounters<RequestCounter> requests,
            CumulativeCounters<ErrorCounter> errors,
            CumulativeCounters<String> jobFailures) {
    }

    private final HostProcFilesReader procReader;
    private final DataDiskReader diskReader;
    private final InstanceMeterReader meterReader;
    private final HttpMeterReader httpReader;
    private final DatabaseVitalsReader databaseReader;
    private final BackupStatusSource backupStatusSource;
    private final Clock clock;
    private Baseline baseline;

    public PanelMetricsReportBuilder(
            HostProcFilesReader procReader,
            DataDiskReader diskReader,
            InstanceMeterReader meterReader,
            HttpMeterReader httpReader,
            DatabaseVitalsReader databaseReader,
            BackupStatusSource backupStatusSource,
            Clock clock) {
        this.procReader = procReader;
        this.diskReader = diskReader;
        this.meterReader = meterReader;
        this.httpReader = httpReader;
        this.databaseReader = databaseReader;
        this.backupStatusSource = backupStatusSource;
        this.clock = clock;
    }

    public synchronized InstanceMetricsReport build() {
        Instant now = clock.instant();
        CpuTicks cpuTicks = read("host.cpu", procReader::readCpuTicks);
        CumulativeCounters<RequestCounter> requests = httpReader.readRequestCounters();
        CumulativeCounters<ErrorCounter> errors = httpReader.readErrorCounters();
        CumulativeCounters<String> jobFailures = meterReader.readScheduledJobFailureCounters();
        Baseline previous = baseline;
        baseline = new Baseline(now, cpuTicks, requests, errors, jobFailures);

        boolean cpuDropped = previous != null && cpuTicks != null && previous.cpuTicks() != null && cpuTicks.droppedSince(previous.cpuTicks());
        boolean requestsDropped = previous != null && requests.droppedSince(previous.requests());
        boolean errorsDropped = previous != null && errors.droppedSince(previous.errors());
        boolean jobsDropped = previous != null && jobFailures.droppedSince(previous.jobFailures());
        boolean partial = previous == null || cpuDropped || requestsDropped || errorsDropped || jobsDropped;
        int windowSeconds = previous == null ? 0 : (int) Math.min(Integer.MAX_VALUE, Duration.between(previous.at(), now).toSeconds());

        Double cpuPercent = previous == null ? null : cpuPercentSince(cpuTicks, previous.cpuTicks());
        InstanceMetricsReport.Http http = httpWindow(previous, requests, errors, requestsDropped, errorsDropped);
        Integer jobsFailing = previous == null || jobsDropped ? null : failingJobs(jobFailures, previous.jobFailures());

        return new InstanceMetricsReport(
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS),
                windowSeconds,
                partial,
                host(cpuPercent),
                jvm(),
                http,
                database(),
                app(now, jobsFailing));
    }

    private InstanceMetricsReport.Http httpWindow(
            Baseline previous,
            CumulativeCounters<RequestCounter> requests,
            CumulativeCounters<ErrorCounter> errors,
            boolean requestsDropped,
            boolean errorsDropped) {
        if (previous == null) {
            return null;
        }
        Map<ErrorCounter, Long> errorDeltas = errorsDropped ? Map.of() : errors.deltaSince(previous.errors());
        if (requestsDropped) {
            return HttpTrafficSummary.withoutRequestCounts(errorDeltas);
        }
        return HttpTrafficSummary.summarize(requests.deltaSince(previous.requests()), errorDeltas);
    }

    private static Double cpuPercentSince(CpuTicks current, CpuTicks previous) {
        if (current == null || previous == null) {
            return null;
        }
        return current.busyPercentSince(previous).orElse(null);
    }

    private static Integer failingJobs(CumulativeCounters<String> current, CumulativeCounters<String> previous) {
        long failing = current.deltaSince(previous).values().stream().filter(delta -> delta > 0).count();
        return (int) failing;
    }

    private InstanceMetricsReport.Host host(Double cpuPercent) {
        Double load1 = read("host.load", procReader::readLoadAverageOneMinute);
        Long uptime = read("host.uptime", procReader::readUptimeSeconds);
        HostProcFilesReader.MemoryBytes memory = read("host.memory", procReader::readMemory);
        DataDiskReader.DiskBytes disk = read("host.disk", diskReader::read);
        return new InstanceMetricsReport.Host(
                cpuPercent,
                load1,
                memory == null ? null : memory.total(),
                memory == null ? null : memory.available(),
                disk == null ? null : disk.total(),
                disk == null ? null : disk.free(),
                uptime);
    }

    private InstanceMetricsReport.Jvm jvm() {
        return new InstanceMetricsReport.Jvm(
                read("jvm.heap.used", meterReader::readHeapUsedBytes),
                read("jvm.heap.max", meterReader::readHeapMaxBytes),
                read("jvm.cpu", meterReader::readProcessCpuPercent),
                read("jvm.uptime", meterReader::readProcessUptimeSeconds));
    }

    private InstanceMetricsReport.Database database() {
        return new InstanceMetricsReport.Database(
                read("db.pool.active", meterReader::readPoolActive),
                read("db.pool.max", meterReader::readPoolMax),
                read("db.pool.pending", meterReader::readPoolPending),
                read("db.size", databaseReader::readSizeBytes),
                read("db.connections", databaseReader::readConnections),
                read("db.max-connections", databaseReader::readMaxConnections),
                read("db.longest-query", databaseReader::readLongestActiveQueryMillis),
                backup(),
                read("db.last-migration", databaseReader::readLastMigrationVersion));
    }

    private InstanceMetricsReport.Backup backup() {
        BackupStatusSnapshot snapshot = read("db.backup", backupStatusSource::read);
        if (snapshot == null) {
            return null;
        }
        LocalDateTime lastSuccessAt = snapshot.lastCompleteBackupAt() == null
                ? null
                : LocalDateTime.ofInstant(snapshot.lastCompleteBackupAt(), clock.getZone());
        return new InstanceMetricsReport.Backup(lastSuccessAt, snapshot.consecutiveFailures() == 0);
    }

    private InstanceMetricsReport.App app(Instant now, Integer jobsFailing) {
        List<ScheduledJobReading> jobs = read("app.jobs", this::scheduledJobs);
        Integer stale = jobs == null ? null : ScheduledJobStaleness.countStale(jobs, now, false);
        Integer staleCritical = jobs == null ? null : ScheduledJobStaleness.countStale(jobs, now, true);
        return new InstanceMetricsReport.App(
                read("app.outbox.oldest", meterReader::readOutboxOldestSeconds),
                read("app.dead-letters", meterReader::readDeadLetters),
                stale,
                staleCritical,
                jobsFailing,
                read("app.circuits", meterReader::readOpenCircuits));
    }

    private Optional<List<ScheduledJobReading>> scheduledJobs() {
        List<ScheduledJobReading> jobs = meterReader.readScheduledJobs();
        return jobs.isEmpty() ? Optional.empty() : Optional.of(jobs);
    }

    private <T> T read(String source, Supplier<Optional<T>> reading) {
        try {
            return reading.get().orElse(null);
        } catch (RuntimeException failure) {
            log.warn("Fuente de métricas {} sin dato: {}", source, failure.getClass().getSimpleName());
            return null;
        }
    }
}
