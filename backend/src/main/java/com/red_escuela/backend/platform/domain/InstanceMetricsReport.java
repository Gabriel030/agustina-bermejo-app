package com.red_escuela.backend.platform.domain;

import java.time.LocalDateTime;
import java.util.List;

public record InstanceMetricsReport(
        LocalDateTime sampledAt,
        int windowSeconds,
        boolean partial,
        Host host,
        Jvm jvm,
        Http http,
        Database database,
        App app) {

    public InstanceMetricsReport {
        host = host == null ? Host.noData() : host;
        jvm = jvm == null ? Jvm.noData() : jvm;
        http = http == null ? Http.noData() : http;
        database = database == null ? Database.noData() : database;
        app = app == null ? App.noData() : app;
    }

    public record Host(
            Double cpuPercent,
            Double load1,
            Long memTotalBytes,
            Long memAvailableBytes,
            Long diskTotalBytes,
            Long diskFreeBytes,
            Long uptimeSeconds) {

        static Host noData() {
            return new Host(null, null, null, null, null, null, null);
        }
    }

    public record Jvm(Long heapUsedBytes, Long heapMaxBytes, Double processCpuPercent, Long uptimeSeconds) {

        static Jvm noData() {
            return new Jvm(null, null, null, null);
        }
    }

    public record Http(
            Integer total,
            Integer status2xx,
            Integer status3xx,
            Integer status4xx,
            Integer status5xx,
            Integer p50Ms,
            Integer p95Ms,
            Integer p99Ms,
            List<RouteTraffic> topRoutes,
            List<ErrorCodeCount> topErrorCodes) {

        public Http {
            topRoutes = topRoutes == null ? List.of() : List.copyOf(topRoutes);
            topErrorCodes = topErrorCodes == null ? List.of() : List.copyOf(topErrorCodes);
        }

        static Http noData() {
            return new Http(null, null, null, null, null, null, null, null, null, null);
        }
    }

    public record RouteTraffic(String method, String route, Integer count, Integer errors4xx, Integer errors5xx, Integer p95Ms) {
    }

    public record ErrorCodeCount(Integer status, String code, Integer count) {
    }

    public record Database(
            Integer poolActive,
            Integer poolMax,
            Integer poolPending,
            Long sizeBytes,
            Integer connections,
            Integer maxConnections,
            Long longestQueryMs,
            Backup backup,
            Integer lastMigration) {

        public Database {
            backup = backup == null ? new Backup(null, null) : backup;
        }

        static Database noData() {
            return new Database(null, null, null, null, null, null, null, null, null);
        }
    }

    public record Backup(LocalDateTime lastSuccessAt, Boolean lastRunOk) {
    }

    public record App(
            Long outboxOldestSeconds,
            Integer deadLetters,
            Integer jobsStale,
            Integer jobsStaleCritical,
            Integer jobsFailing,
            Integer circuitsOpen) {

        static App noData() {
            return new App(null, null, null, null, null, null);
        }
    }
}
