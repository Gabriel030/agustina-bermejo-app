package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.InstanceLastHourSummary;
import com.red_escuela.backend.platform.domain.InstanceLastReport;
import com.red_escuela.backend.platform.domain.InstanceLastReportView;
import com.red_escuela.backend.platform.domain.InstanceMetricsReport;
import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record InstanceLastReportResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) @Nullable ReportResponse report,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) @Nullable LastHourResponse lastHour) {

    public record ReportResponse(
            LocalDateTime sampledAt,
            @Nullable LocalDateTime receivedAt,
            @Nullable Integer intervalSeconds,
            int windowSeconds,
            boolean partial,
            @Nullable String appVersion,
            HostResponse host,
            JvmResponse jvm,
            HttpResponse http,
            DatabaseResponse database,
            AppResponse app) {
    }

    public record HostResponse(
            @Nullable Percentage cpuPercent,
            @Nullable BigDecimal load1,
            @Nullable Long memTotalBytes,
            @Nullable Long memAvailableBytes,
            @Nullable Long diskTotalBytes,
            @Nullable Long diskFreeBytes,
            @Nullable Long uptimeSeconds) {
    }

    public record JvmResponse(
            @Nullable Long heapUsedBytes,
            @Nullable Long heapMaxBytes,
            @Nullable Percentage processCpuPercent,
            @Nullable Long uptimeSeconds) {
    }

    public record HttpResponse(
            @Nullable Integer total,
            @Nullable Integer status2xx,
            @Nullable Integer status3xx,
            @Nullable Integer status4xx,
            @Nullable Integer status5xx,
            @Nullable Integer p50Ms,
            @Nullable Integer p95Ms,
            @Nullable Integer p99Ms,
            List<RouteResponse> topRoutes,
            List<TopErrorCodeResponse> topErrorCodes) {
    }

    public record RouteResponse(
            String method, String route, @Nullable Integer count, @Nullable Integer errors4xx,
            @Nullable Integer errors5xx, @Nullable Integer p95Ms) {
    }

    public record TopErrorCodeResponse(@Nullable Integer status, String code, @Nullable Integer count) {
    }

    public record DatabaseResponse(
            @Nullable Integer poolActive,
            @Nullable Integer poolMax,
            @Nullable Integer poolPending,
            @Nullable Long sizeBytes,
            @Nullable Integer connections,
            @Nullable Integer maxConnections,
            @Nullable Long longestQueryMs,
            BackupResponse backup,
            @Nullable Integer lastMigration) {
    }

    public record BackupResponse(@Nullable LocalDateTime lastSuccessAt, @Nullable Boolean lastRunOk) {
    }

    public record AppResponse(
            @Nullable Long outboxOldestSeconds,
            @Nullable Integer deadLetters,
            @Nullable Integer jobsStale,
            @Nullable Integer jobsStaleCritical,
            @Nullable Integer jobsFailing,
            @Nullable Integer circuitsOpen) {
    }

    public record LastHourResponse(
            LocalDateTime from,
            LocalDateTime to,
            int samples,
            long requestsTotal,
            long requests4xx,
            long requests5xx,
            @Nullable Percentage maxHostCpuPercent,
            @Nullable Percentage maxHeapUsedPercent) {
    }

    public static InstanceLastReportResponse of(InstanceLastReportView view) {
        ReportResponse report = view.report() == null ? null : reportOf(view.report());
        LastHourResponse lastHour = view.lastHour() == null ? null : lastHourOf(view.lastHour());
        return new InstanceLastReportResponse(report, lastHour);
    }

    private static ReportResponse reportOf(InstanceLastReport report) {
        return new ReportResponse(
                report.sampledAt(), report.receivedAt(), report.intervalSeconds(), report.windowSeconds(), report.partial(),
                report.appVersion(), hostOf(report.host()), jvmOf(report.jvm()), httpOf(report.http()),
                databaseOf(report.database()), appOf(report.app()));
    }

    private static HostResponse hostOf(InstanceLastReport.Host host) {
        return new HostResponse(
                host.cpuPercent(), host.load1(), host.memTotalBytes(), host.memAvailableBytes(),
                host.diskTotalBytes(), host.diskFreeBytes(), host.uptimeSeconds());
    }

    private static JvmResponse jvmOf(InstanceLastReport.Jvm jvm) {
        return new JvmResponse(jvm.heapUsedBytes(), jvm.heapMaxBytes(), jvm.processCpuPercent(), jvm.uptimeSeconds());
    }

    private static HttpResponse httpOf(InstanceLastReport.Http http) {
        return new HttpResponse(
                http.total(), http.status2xx(), http.status3xx(), http.status4xx(), http.status5xx(),
                http.p50Ms(), http.p95Ms(), http.p99Ms(),
                http.topRoutes().stream().map(InstanceLastReportResponse::routeOf).toList(),
                http.topErrorCodes().stream().map(InstanceLastReportResponse::errorCodeOf).toList());
    }

    private static RouteResponse routeOf(InstanceMetricsReport.RouteTraffic route) {
        return new RouteResponse(route.method(), route.route(), route.count(), route.errors4xx(), route.errors5xx(), route.p95Ms());
    }

    private static TopErrorCodeResponse errorCodeOf(InstanceMetricsReport.ErrorCodeCount errorCode) {
        return new TopErrorCodeResponse(errorCode.status(), errorCode.code(), errorCode.count());
    }

    private static DatabaseResponse databaseOf(InstanceLastReport.Database database) {
        return new DatabaseResponse(
                database.poolActive(), database.poolMax(), database.poolPending(), database.sizeBytes(),
                database.connections(), database.maxConnections(), database.longestQueryMs(),
                new BackupResponse(database.backupLastSuccessAt(), database.backupLastRunOk()), database.lastMigration());
    }

    private static AppResponse appOf(InstanceLastReport.App app) {
        return new AppResponse(
                app.outboxOldestSeconds(), app.deadLetters(), app.jobsStale(), app.jobsStaleCritical(),
                app.jobsFailing(), app.circuitsOpen());
    }

    private static LastHourResponse lastHourOf(InstanceLastHourSummary lastHour) {
        return new LastHourResponse(
                lastHour.from(), lastHour.to(), lastHour.samples(), lastHour.requestsTotal(), lastHour.requests4xx(),
                lastHour.requests5xx(), lastHour.maxHostCpuPercent(), lastHour.maxHeapUsedPercent());
    }
}
