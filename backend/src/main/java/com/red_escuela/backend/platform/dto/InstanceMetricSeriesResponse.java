package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.MetricPoint;
import com.red_escuela.backend.platform.domain.MetricSeries;
import com.red_escuela.backend.platform.domain.MetricUnit;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record InstanceMetricSeriesResponse(
        String metric,
        MetricUnit unit,
        LocalDateTime from,
        LocalDateTime to,
        int stepSeconds,
        boolean summarizedByHour,
        List<MetricPointResponse> points) {

    public record MetricPointResponse(
            LocalDateTime at,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) @Nullable BigDecimal value) {
    }

    public static InstanceMetricSeriesResponse of(MetricSeries series) {
        List<MetricPointResponse> points = series.points().stream().map(InstanceMetricSeriesResponse::pointOf).toList();
        return new InstanceMetricSeriesResponse(
                series.kind().publicName(),
                series.kind().unit(),
                series.interval().from(),
                series.interval().to(),
                series.interval().stepSeconds(),
                series.kind().summarizedByHour(),
                points);
    }

    private static MetricPointResponse pointOf(MetricPoint point) {
        return new MetricPointResponse(point.at(), point.value());
    }
}
