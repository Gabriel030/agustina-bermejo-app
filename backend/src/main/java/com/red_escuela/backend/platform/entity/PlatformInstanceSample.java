package com.red_escuela.backend.platform.entity;

import com.red_escuela.backend.platform.domain.InstanceMetricsReport;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.persistence.PercentagePointsConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Getter
@Entity
@Table(name = "platform_instance_sample")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformInstanceSample {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "institute_id", nullable = false, updatable = false)
    private Long instituteId;

    @Column(name = "sampled_at", nullable = false, updatable = false)
    private LocalDateTime sampledAt;

    @Column(name = "window_seconds", nullable = false)
    private int windowSeconds;

    @Column(name = "partial", nullable = false)
    private boolean partial;

    @Convert(converter = PercentagePointsConverter.class)
    @Column(name = "host_cpu_percent", precision = 5, scale = 2)
    private Percentage hostCpuPercent;

    @Column(name = "host_load1", precision = 6, scale = 2)
    private BigDecimal hostLoad1;

    @Column(name = "host_mem_total_bytes")
    private Long hostMemTotalBytes;

    @Column(name = "host_mem_available_bytes")
    private Long hostMemAvailableBytes;

    @Column(name = "host_disk_total_bytes")
    private Long hostDiskTotalBytes;

    @Column(name = "host_disk_free_bytes")
    private Long hostDiskFreeBytes;

    @Column(name = "host_uptime_seconds")
    private Long hostUptimeSeconds;

    @Column(name = "jvm_heap_used_bytes")
    private Long jvmHeapUsedBytes;

    @Column(name = "jvm_heap_max_bytes")
    private Long jvmHeapMaxBytes;

    @Convert(converter = PercentagePointsConverter.class)
    @Column(name = "process_cpu_percent", precision = 5, scale = 2)
    private Percentage processCpuPercent;

    @Column(name = "process_uptime_seconds")
    private Long processUptimeSeconds;

    @Column(name = "requests_total")
    private Integer requestsTotal;

    @Column(name = "requests_2xx")
    private Integer requests2xx;

    @Column(name = "requests_3xx")
    private Integer requests3xx;

    @Column(name = "requests_4xx")
    private Integer requests4xx;

    @Column(name = "requests_5xx")
    private Integer requests5xx;

    @Column(name = "latency_p50_ms")
    private Integer latencyP50Ms;

    @Column(name = "latency_p95_ms")
    private Integer latencyP95Ms;

    @Column(name = "latency_p99_ms")
    private Integer latencyP99Ms;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "pool_active")
    private Integer poolActive;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "pool_max")
    private Integer poolMax;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "pool_pending")
    private Integer poolPending;

    @Column(name = "db_size_bytes")
    private Long dbSizeBytes;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "db_connections")
    private Integer dbConnections;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "db_max_connections")
    private Integer dbMaxConnections;

    @Column(name = "db_longest_query_ms")
    private Long dbLongestQueryMs;

    @Column(name = "backup_last_success_at")
    private LocalDateTime backupLastSuccessAt;

    @Column(name = "backup_last_run_ok")
    private Boolean backupLastRunOk;

    @Column(name = "outbox_oldest_seconds")
    private Long outboxOldestSeconds;

    @Column(name = "dead_letters")
    private Integer deadLetters;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "jobs_stale")
    private Integer jobsStale;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "jobs_stale_critical")
    private Integer jobsStaleCritical;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "jobs_failing")
    private Integer jobsFailing;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "circuits_open")
    private Integer circuitsOpen;

    @Column(name = "app_version", length = 60)
    private String appVersion;

    @Column(name = "last_migration")
    private Integer lastMigration;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "top_routes", columnDefinition = "jsonb")
    private List<InstanceMetricsReport.RouteTraffic> topRoutes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "top_error_codes", columnDefinition = "jsonb")
    private List<InstanceMetricsReport.ErrorCodeCount> topErrorCodes;

    public static PlatformInstanceSample fromReport(Long instituteId, String appVersion, InstanceMetricsReport report) {
        PlatformInstanceSample sample = new PlatformInstanceSample();
        sample.instituteId = instituteId;
        sample.appVersion = appVersion;
        sample.sampledAt = report.sampledAt();
        sample.windowSeconds = report.windowSeconds();
        sample.partial = report.partial();
        sample.takeHost(report.host());
        sample.takeJvm(report.jvm());
        sample.takeHttp(report.http());
        sample.takeDatabase(report.database());
        sample.takeApp(report.app());
        return sample;
    }

    private void takeHost(InstanceMetricsReport.Host host) {
        hostCpuPercent = percentageOf(host.cpuPercent());
        hostLoad1 = twoDecimals(host.load1());
        hostMemTotalBytes = host.memTotalBytes();
        hostMemAvailableBytes = host.memAvailableBytes();
        hostDiskTotalBytes = host.diskTotalBytes();
        hostDiskFreeBytes = host.diskFreeBytes();
        hostUptimeSeconds = host.uptimeSeconds();
    }

    private void takeJvm(InstanceMetricsReport.Jvm jvm) {
        jvmHeapUsedBytes = jvm.heapUsedBytes();
        jvmHeapMaxBytes = jvm.heapMaxBytes();
        processCpuPercent = percentageOf(jvm.processCpuPercent());
        processUptimeSeconds = jvm.uptimeSeconds();
    }

    private void takeHttp(InstanceMetricsReport.Http http) {
        requestsTotal = http.total();
        requests2xx = http.status2xx();
        requests3xx = http.status3xx();
        requests4xx = http.status4xx();
        requests5xx = http.status5xx();
        latencyP50Ms = http.p50Ms();
        latencyP95Ms = http.p95Ms();
        latencyP99Ms = http.p99Ms();
        topRoutes = http.topRoutes();
        topErrorCodes = http.topErrorCodes();
    }

    private void takeDatabase(InstanceMetricsReport.Database database) {
        poolActive = database.poolActive();
        poolMax = database.poolMax();
        poolPending = database.poolPending();
        dbSizeBytes = database.sizeBytes();
        dbConnections = database.connections();
        dbMaxConnections = database.maxConnections();
        dbLongestQueryMs = database.longestQueryMs();
        backupLastSuccessAt = database.backup().lastSuccessAt();
        backupLastRunOk = database.backup().lastRunOk();
        lastMigration = database.lastMigration();
    }

    private void takeApp(InstanceMetricsReport.App app) {
        outboxOldestSeconds = app.outboxOldestSeconds();
        deadLetters = app.deadLetters();
        jobsStale = app.jobsStale();
        jobsStaleCritical = app.jobsStaleCritical();
        jobsFailing = app.jobsFailing();
        circuitsOpen = app.circuitsOpen();
    }

    private static Percentage percentageOf(Double points) {
        return Optional.ofNullable(points)
                .map(BigDecimal::valueOf)
                .map(Percentage::ofPoints)
                .orElse(null);
    }

    private static BigDecimal twoDecimals(Double value) {
        return Optional.ofNullable(value)
                .map(BigDecimal::valueOf)
                .map(decimal -> decimal.setScale(2, RoundingMode.HALF_UP))
                .orElse(null);
    }
}
