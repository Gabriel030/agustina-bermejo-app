package com.red_escuela.backend.platform.specialist;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.red_escuela.backend.platform.domain.BackupStatusSnapshot;
import com.red_escuela.backend.platform.domain.BackupStatusSource;
import com.red_escuela.backend.platform.domain.InstanceMetricsReport;
import com.red_escuela.backend.platform.dto.InstanceMetricsReportRequest;
import com.red_escuela.backend.platform.infrastructure.DataDiskReader;
import com.red_escuela.backend.platform.infrastructure.DatabaseVitalsReader;
import com.red_escuela.backend.platform.infrastructure.HostProcFilesReader;
import com.red_escuela.backend.platform.infrastructure.HttpMeterReader;
import com.red_escuela.backend.platform.infrastructure.InstanceMeterReader;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PanelMetricsReportBuilderTest {

    private static final Instant START = Instant.parse("2026-12-21T12:00:00Z");

    @TempDir
    Path proc;

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final DatabaseVitalsReader databaseReader = mock(DatabaseVitalsReader.class);
    private final DataDiskReader diskReader = mock(DataDiskReader.class);
    private final MutableClock clock = new MutableClock(START);
    private BackupStatusSource backupSource = Optional::empty;

    @BeforeEach
    void healthyDatabase() {
        when(databaseReader.readSizeBytes()).thenReturn(Optional.of(734003200L));
        when(databaseReader.readConnections()).thenReturn(Optional.of(9));
        when(databaseReader.readMaxConnections()).thenReturn(Optional.of(100));
        when(databaseReader.readLongestActiveQueryMillis()).thenReturn(Optional.of(120L));
        when(databaseReader.readLastMigrationVersion()).thenReturn(Optional.of(656));
        when(diskReader.read()).thenReturn(Optional.of(new DataDiskReader.DiskBytes(500L, 300L)));
    }

    private PanelMetricsReportBuilder builder() {
        return new PanelMetricsReportBuilder(
                new HostProcFilesReader(proc.toString()), diskReader, new InstanceMeterReader(registry),
                new HttpMeterReader(registry), databaseReader, backupSource, clock);
    }

    private void writeProc(long total, long idle) throws IOException {
        Files.writeString(proc.resolve("stat"), "cpu  " + (total - idle) + " 0 0 " + idle + " 0 0 0 0 0 0\n");
        Files.writeString(proc.resolve("loadavg"), "0.70 0.5 0.3 1/2 3\n");
        Files.writeString(proc.resolve("uptime"), "1209600.00 1.00\n");
        Files.writeString(proc.resolve("meminfo"), "MemTotal: 16777216 kB\nMemAvailable: 9437184 kB\n");
    }

    private void gauge(String name, Tags tags, double value) {
        Gauge.builder(name, () -> value).tags(tags).register(registry);
    }

    private void request(String method, String uri, String status) {
        registry.timer("http.server.requests", "method", method, "uri", uri, "status", status).record(Duration.ofMillis(5));
    }

    @Test
    void givenTheFirstReport_whenBuilt_thenItIsPartialWithoutWindowDeltasButWithPointInTimeValues() throws IOException {
        writeProc(1000, 800);
        request("GET", "/a", "200");

        InstanceMetricsReport report = builder().build();

        assertThat(report.partial()).isTrue();
        assertThat(report.windowSeconds()).isZero();
        assertThat(report.sampledAt()).isEqualTo(LocalDateTime.of(2026, 12, 21, 12, 0, 0));
        assertThat(report.host().cpuPercent()).isNull();
        assertThat(report.host().load1()).isEqualTo(0.70);
        assertThat(report.host().memTotalBytes()).isEqualTo(17179869184L);
        assertThat(report.host().diskFreeBytes()).isEqualTo(300L);
        assertThat(report.http().total()).isNull();
        assertThat(report.database().sizeBytes()).isEqualTo(734003200L);
        assertThat(report.database().lastMigration()).isEqualTo(656);
    }

    @Test
    void givenTwoWindows_whenTheSecondIsBuilt_thenItCountsOnlyWhatIsNewAndMeasuresCpuByDelta() throws IOException {
        PanelMetricsReportBuilder builder = builder();
        writeProc(1000, 800);
        request("GET", "/a", "200");
        request("GET", "/a", "200");
        builder.build();
        clock.advance(Duration.ofSeconds(60));
        writeProc(1200, 950);
        request("GET", "/a", "200");
        request("GET", "/a", "404");
        registry.counter("api.errors", "status", "404", "code", "NOT_FOUND").increment();

        InstanceMetricsReport report = builder.build();

        assertThat(report.partial()).isFalse();
        assertThat(report.windowSeconds()).isEqualTo(60);
        assertThat(report.host().cpuPercent()).isEqualTo(25.0);
        assertThat(report.http().total()).isEqualTo(2);
        assertThat(report.http().status2xx()).isEqualTo(1);
        assertThat(report.http().status4xx()).isEqualTo(1);
        assertThat(report.http().topRoutes()).containsExactly(new InstanceMetricsReport.RouteTraffic("GET", "/a", 2, 1, 0, null));
        assertThat(report.http().topErrorCodes()).containsExactly(new InstanceMetricsReport.ErrorCodeCount(404, "NOT_FOUND", 1));
        assertThat(report.http().p95Ms()).isNull();
    }

    @Test
    void givenACounterThatWentDown_whenTheNextWindowIsBuilt_thenItIsPartialAndItsDeltasAreNull() throws IOException {
        writeProc(1000, 800);
        request("GET", "/a", "200");
        request("GET", "/a", "200");
        PanelMetricsReportBuilder builder = builder();
        builder.build();
        clock.advance(Duration.ofSeconds(60));
        registry.clear();
        request("GET", "/a", "200");

        InstanceMetricsReport report = builder.build();

        assertThat(report.partial()).isTrue();
        assertThat(report.http().total()).isNull();
        assertThat(report.http().status2xx()).isNull();
        assertThat(report.http().topRoutes()).isEmpty();
        assertThat(report.windowSeconds()).isEqualTo(60);
    }

    @Test
    void givenUnreadableProcFilesAndABrokenDatabase_whenBuilt_thenThoseFieldsAreNullAndTheRestIsFilled() {
        when(databaseReader.readSizeBytes()).thenThrow(new IllegalStateException("connection refused for user maria"));
        when(diskReader.read()).thenReturn(Optional.empty());

        InstanceMetricsReport report = builder().build();

        assertThat(report.host().cpuPercent()).isNull();
        assertThat(report.host().load1()).isNull();
        assertThat(report.host().memTotalBytes()).isNull();
        assertThat(report.host().diskTotalBytes()).isNull();
        assertThat(report.database().sizeBytes()).isNull();
        assertThat(report.database().connections()).isEqualTo(9);
    }

    @Test
    void givenJvmPoolOutboxJobsAndCircuitMeters_whenBuilt_thenAppAndJvmFieldsAreFilled() {
        gauge("jvm.memory.used", Tags.of("area", "heap", "id", "eden"), 100.0);
        gauge("jvm.memory.used", Tags.of("area", "heap", "id", "old"), 50.0);
        gauge("jvm.memory.used", Tags.of("area", "nonheap", "id", "meta"), 999.0);
        gauge("jvm.memory.max", Tags.of("area", "heap", "id", "old"), 800.0);
        gauge("process.cpu.usage", Tags.empty(), 0.041);
        gauge("process.uptime", Tags.empty(), 86400.0);
        gauge("hikaricp.connections.active", Tags.empty(), 3.0);
        gauge("hikaricp.connections.max", Tags.empty(), 20.0);
        gauge("hikaricp.connections.pending", Tags.empty(), 0.0);
        gauge("modulith.events.oldest.incomplete.seconds", Tags.empty(), 7.0);
        gauge("modulith.events.dead.letter", Tags.empty(), 2.0);
        gauge("resilience.circuitbreaker.state", Tags.of("name", "mail"), 1.0);
        gauge("resilience.circuitbreaker.state", Tags.of("name", "google"), 0.0);
        long staleSeconds = (long) (1.25 * 3600 + 900) + 100;
        long staleSuccessEpoch = START.getEpochSecond() - staleSeconds;
        gauge("scheduled.job.last.success.epoch.seconds", Tags.of("job", "SomeJob"), staleSuccessEpoch);
        gauge("scheduled.job.last.success.epoch.seconds", Tags.of("job", "NightlyBillingJob"), staleSuccessEpoch);
        gauge("scheduled.job.expected.interval.seconds", Tags.of("job", "SomeJob"), 3600);
        gauge("scheduled.job.expected.interval.seconds", Tags.of("job", "NightlyBillingJob"), 3600);

        InstanceMetricsReport report = builder().build();

        assertThat(report.jvm().heapUsedBytes()).isEqualTo(150L);
        assertThat(report.jvm().heapMaxBytes()).isEqualTo(800L);
        assertThat(report.jvm().processCpuPercent()).isEqualTo(4.1);
        assertThat(report.jvm().uptimeSeconds()).isEqualTo(86400L);
        assertThat(report.database().poolActive()).isEqualTo(3);
        assertThat(report.database().poolMax()).isEqualTo(20);
        assertThat(report.app().outboxOldestSeconds()).isEqualTo(7L);
        assertThat(report.app().deadLetters()).isEqualTo(2);
        assertThat(report.app().circuitsOpen()).isEqualTo(1);
        assertThat(report.app().jobsStale()).isEqualTo(1);
        assertThat(report.app().jobsStaleCritical()).isEqualTo(1);
    }

    @Test
    void givenAJobThatFailedInTheWindow_whenTheSecondReportIsBuilt_thenItIsCountedAsFailing() {
        PanelMetricsReportBuilder builder = builder();
        registry.counter("scheduled.job.failures", "job", "SomeJob", "cause", "IllegalStateException").increment();
        builder.build();
        clock.advance(Duration.ofSeconds(60));
        registry.counter("scheduled.job.failures", "job", "SomeJob", "cause", "IllegalStateException").increment();
        registry.counter("scheduled.job.failures", "job", "OtherJob", "cause", "IllegalStateException");

        assertThat(builder.build().app().jobsFailing()).isEqualTo(1);
        clock.advance(Duration.ofSeconds(60));
        assertThat(builder.build().app().jobsFailing()).isZero();
    }

    @Test
    void givenABackupSnapshot_whenBuilt_thenLastSuccessAndRunOutcomeAreReported() {
        backupSource = () -> Optional.of(new BackupStatusSnapshot(
                START, 4, Instant.parse("2026-12-21T03:12:00Z"), null, List.of(), null, List.of(), 0));

        InstanceMetricsReport.Backup backup = builder().build().database().backup();

        assertThat(backup.lastSuccessAt()).isEqualTo(LocalDateTime.of(2026, 12, 21, 3, 12, 0));
        assertThat(backup.lastRunOk()).isTrue();
    }

    @Test
    void givenAFullReport_whenSerializedAsTheWireDoes_thenItPassesTheValidationOfTheIngestionRequest() throws IOException {
        PanelMetricsReportBuilder builder = builder();
        writeProc(1000, 800);
        request("GET", "/students/{id}", "200");
        builder.build();
        clock.advance(Duration.ofSeconds(60));
        writeProc(1200, 950);
        request("GET", "/students/{id}", "500");
        registry.counter("api.errors", "status", "500", "code", "INTERNAL_ERROR").increment();
        InstanceMetricsReport report = builder.build();
        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

        InstanceMetricsReportRequest request = mapper.readValue(mapper.writeValueAsString(report), InstanceMetricsReportRequest.class);
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

        assertThat(validator.validate(request)).isEmpty();
        assertThat(request.toDomain()).isEqualTo(report);
    }

    private static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
