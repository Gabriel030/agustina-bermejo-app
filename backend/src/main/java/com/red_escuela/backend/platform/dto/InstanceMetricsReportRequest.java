package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.InstanceMetricsReport;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public record InstanceMetricsReportRequest(
        @NotNull LocalDateTime sampledAt,
        @NotNull @PositiveOrZero Integer windowSeconds,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) boolean partial,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Valid HostRequest host,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Valid JvmRequest jvm,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Valid HttpRequest http,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Valid DatabaseRequest database,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Valid AppRequest app) {

    private static final String PERCENT_MAX = "100";
    private static final int SMALL_MAX = 32767;

    public InstanceMetricsReport toDomain() {
        return new InstanceMetricsReport(
                sampledAt,
                windowSeconds,
                partial,
                Optional.ofNullable(host).map(HostRequest::toDomain).orElse(null),
                Optional.ofNullable(jvm).map(JvmRequest::toDomain).orElse(null),
                Optional.ofNullable(http).map(HttpRequest::toDomain).orElse(null),
                Optional.ofNullable(database).map(DatabaseRequest::toDomain).orElse(null),
                Optional.ofNullable(app).map(AppRequest::toDomain).orElse(null));
    }

    public record HostRequest(
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @DecimalMin("0") @DecimalMax(PERCENT_MAX) Double cpuPercent,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @DecimalMin("0") @DecimalMax("9999.99") Double load1,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Long memTotalBytes,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Long memAvailableBytes,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Long diskTotalBytes,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Long diskFreeBytes,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Long uptimeSeconds) {

        InstanceMetricsReport.Host toDomain() {
            return new InstanceMetricsReport.Host(cpuPercent, load1, memTotalBytes, memAvailableBytes, diskTotalBytes, diskFreeBytes, uptimeSeconds);
        }
    }

    public record JvmRequest(
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Long heapUsedBytes,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Long heapMaxBytes,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @DecimalMin("0") @DecimalMax(PERCENT_MAX) Double processCpuPercent,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Long uptimeSeconds) {

        InstanceMetricsReport.Jvm toDomain() {
            return new InstanceMetricsReport.Jvm(heapUsedBytes, heapMaxBytes, processCpuPercent, uptimeSeconds);
        }
    }

    public record HttpRequest(
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer total,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer status2xx,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer status3xx,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer status4xx,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer status5xx,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer p50Ms,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer p95Ms,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer p99Ms,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 20) List<@Valid @NotNull RouteTrafficRequest> topRoutes,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 10) List<@Valid @NotNull ErrorCodeCountRequest> topErrorCodes) {

        InstanceMetricsReport.Http toDomain() {
            return new InstanceMetricsReport.Http(
                    total, status2xx, status3xx, status4xx, status5xx, p50Ms, p95Ms, p99Ms,
                    Optional.ofNullable(topRoutes).orElse(List.of()).stream().map(RouteTrafficRequest::toDomain).toList(),
                    Optional.ofNullable(topErrorCodes).orElse(List.of()).stream().map(ErrorCodeCountRequest::toDomain).toList());
        }
    }

    public record RouteTrafficRequest(
            @NotNull @Pattern(regexp = "^(GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS)$") String method,
            @NotNull @Size(max = 200) @Pattern(regexp = "^[A-Za-z0-9/{}._()-]*$") String route,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer count,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer errors4xx,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer errors5xx,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer p95Ms) {

        InstanceMetricsReport.RouteTraffic toDomain() {
            return new InstanceMetricsReport.RouteTraffic(method, route, count, errors4xx, errors5xx, p95Ms);
        }
    }

    public record ErrorCodeCountRequest(
            @NotNull @DecimalMin("100") @DecimalMax("599") Integer status,
            @NotNull @Size(max = 80) @Pattern(regexp = "^[A-Za-z0-9_.-]*$") String code,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer count) {

        InstanceMetricsReport.ErrorCodeCount toDomain() {
            return new InstanceMetricsReport.ErrorCodeCount(status, code, count);
        }
    }

    public record DatabaseRequest(
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero @Max(SMALL_MAX) Integer poolActive,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero @Max(SMALL_MAX) Integer poolMax,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero @Max(SMALL_MAX) Integer poolPending,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Long sizeBytes,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero @Max(SMALL_MAX) Integer connections,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero @Max(SMALL_MAX) Integer maxConnections,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Long longestQueryMs,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Valid BackupRequest backup,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer lastMigration) {

        InstanceMetricsReport.Database toDomain() {
            InstanceMetricsReport.Backup backupReport = Optional.ofNullable(backup).map(BackupRequest::toDomain).orElse(null);
            return new InstanceMetricsReport.Database(
                    poolActive, poolMax, poolPending, sizeBytes, connections, maxConnections, longestQueryMs, backupReport, lastMigration);
        }
    }

    public record BackupRequest(LocalDateTime lastSuccessAt, Boolean lastRunOk) {

        InstanceMetricsReport.Backup toDomain() {
            return new InstanceMetricsReport.Backup(lastSuccessAt, lastRunOk);
        }
    }

    public record AppRequest(
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Long outboxOldestSeconds,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero Integer deadLetters,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero @Max(SMALL_MAX) Integer jobsStale,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero @Max(SMALL_MAX) Integer jobsStaleCritical,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero @Max(SMALL_MAX) Integer jobsFailing,
            @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @PositiveOrZero @Max(SMALL_MAX) Integer circuitsOpen) {

        InstanceMetricsReport.App toDomain() {
            return new InstanceMetricsReport.App(outboxOldestSeconds, deadLetters, jobsStale, jobsStaleCritical, jobsFailing, circuitsOpen);
        }
    }
}
