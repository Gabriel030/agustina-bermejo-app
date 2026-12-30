package com.red_escuela.backend.platform.controller;

import com.red_escuela.backend.platform.domain.InstanceMetricsQuery;
import com.red_escuela.backend.platform.domain.InstanceRoutesQuery;
import com.red_escuela.backend.platform.dto.InstanceMetricSeriesResponse;
import com.red_escuela.backend.platform.dto.InstanceRoutesResponse;
import com.red_escuela.backend.platform.usecase.FindInstanceMetricsUseCase;
import com.red_escuela.backend.platform.usecase.FindInstanceRoutesUseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformInstanceMetricsController {

    private static final String DEFAULT_ROUTES_LIMIT = "20";

    private final FindInstanceMetricsUseCase findInstanceMetrics;
    private final FindInstanceRoutesUseCase findInstanceRoutes;

    public PlatformInstanceMetricsController(FindInstanceMetricsUseCase findInstanceMetrics, FindInstanceRoutesUseCase findInstanceRoutes) {
        this.findInstanceMetrics = findInstanceMetrics;
        this.findInstanceRoutes = findInstanceRoutes;
    }

    @GetMapping("/platform/institutes/{instituteId}/metrics")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public InstanceMetricSeriesResponse findMetrics(
            @PathVariable Long instituteId,
            @RequestParam String metric,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Integer step) {
        InstanceMetricsQuery query = InstanceMetricsQuery.of(instituteId, metric, from, to, step);
        return InstanceMetricSeriesResponse.of(findInstanceMetrics.findInstanceMetrics(query));
    }

    @GetMapping("/platform/institutes/{instituteId}/routes")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public InstanceRoutesResponse findRoutes(
            @PathVariable Long instituteId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "p95") String sort,
            @RequestParam(defaultValue = DEFAULT_ROUTES_LIMIT) int limit) {
        InstanceRoutesQuery query = InstanceRoutesQuery.of(instituteId, from, to, sort, limit);
        return InstanceRoutesResponse.of(findInstanceRoutes.findInstanceRoutes(query));
    }
}
