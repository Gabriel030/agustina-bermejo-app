package com.red_escuela.backend.platform.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

class InstanceMetricsReportPrivacyTest {

    private static final Set<String> ALLOWED_FIELDS = Set.of(
            "InstanceMetricsReportRequest.sampledAt",
            "InstanceMetricsReportRequest.windowSeconds",
            "InstanceMetricsReportRequest.partial",
            "InstanceMetricsReportRequest.host",
            "InstanceMetricsReportRequest.jvm",
            "InstanceMetricsReportRequest.http",
            "InstanceMetricsReportRequest.database",
            "InstanceMetricsReportRequest.app",
            "HostRequest.cpuPercent",
            "HostRequest.load1",
            "HostRequest.memTotalBytes",
            "HostRequest.memAvailableBytes",
            "HostRequest.diskTotalBytes",
            "HostRequest.diskFreeBytes",
            "HostRequest.uptimeSeconds",
            "JvmRequest.heapUsedBytes",
            "JvmRequest.heapMaxBytes",
            "JvmRequest.processCpuPercent",
            "JvmRequest.uptimeSeconds",
            "HttpRequest.total",
            "HttpRequest.status2xx",
            "HttpRequest.status3xx",
            "HttpRequest.status4xx",
            "HttpRequest.status5xx",
            "HttpRequest.p50Ms",
            "HttpRequest.p95Ms",
            "HttpRequest.p99Ms",
            "HttpRequest.topRoutes",
            "HttpRequest.topErrorCodes",
            "RouteTrafficRequest.method",
            "RouteTrafficRequest.route",
            "RouteTrafficRequest.count",
            "RouteTrafficRequest.errors4xx",
            "RouteTrafficRequest.errors5xx",
            "RouteTrafficRequest.p95Ms",
            "ErrorCodeCountRequest.status",
            "ErrorCodeCountRequest.code",
            "ErrorCodeCountRequest.count",
            "DatabaseRequest.poolActive",
            "DatabaseRequest.poolMax",
            "DatabaseRequest.poolPending",
            "DatabaseRequest.sizeBytes",
            "DatabaseRequest.connections",
            "DatabaseRequest.maxConnections",
            "DatabaseRequest.longestQueryMs",
            "DatabaseRequest.backup",
            "DatabaseRequest.lastMigration",
            "BackupRequest.lastSuccessAt",
            "BackupRequest.lastRunOk",
            "AppRequest.outboxOldestSeconds",
            "AppRequest.deadLetters",
            "AppRequest.jobsStale",
            "AppRequest.jobsStaleCritical",
            "AppRequest.jobsFailing",
            "AppRequest.circuitsOpen");

    @Test
    void metricsReportRecordsExposeOnlyTheListedNumericAndRouteTemplateFields() {
        Set<String> found = new TreeSet<>();

        collectFields(InstanceMetricsReportRequest.class, found);

        assertThat(found).containsExactlyInAnyOrderElementsOf(ALLOWED_FIELDS);
    }

    @Test
    void heartbeatRequestOnlyAddsTheIntervalTheAdminsTheBrandingOutcomesAndTheMetricsToTheExistingFields() {
        List<String> components = new ArrayList<>();
        for (RecordComponent component : InstituteHeartbeatRequest.class.getRecordComponents()) {
            components.add(component.getName());
        }

        assertThat(components).containsExactly("appVersion", "intervalSeconds", "modules", "results", "admins", "adminResults", "brandingOutcomes", "metrics");
    }

    private void collectFields(Class<?> recordType, Set<String> found) {
        for (RecordComponent component : recordType.getRecordComponents()) {
            found.add(recordType.getSimpleName() + "." + component.getName());
            nestedRecordOf(component).ifPresent(nested -> collectFields(nested, found));
        }
    }

    private Optional<Class<?>> nestedRecordOf(RecordComponent component) {
        Type type = component.getGenericType();
        if (type instanceof ParameterizedType parameterized) {
            type = parameterized.getActualTypeArguments()[0];
        }
        if (type instanceof Class<?> candidate && candidate.isRecord()) {
            return Optional.of(candidate);
        }
        return Optional.empty();
    }
}
