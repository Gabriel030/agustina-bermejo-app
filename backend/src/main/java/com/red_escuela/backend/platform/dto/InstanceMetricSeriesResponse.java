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
        List<PointResponse> points) {

    public record PointResponse(
            LocalDateTime at,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) @Nullable BigDecimal value) {
    }

    public static InstanceMetricSeriesResponse of(MetricSeries series) {
        List<PointResponse> points = series.points().stream().map(InstanceMetricSeriesResponse::pointOf).toList();
        return new InstanceMetricSeriesResponse(
                series.kind().publicName(),
                series.kind().unit(),
                series.interval().from(),
                series.interval().to(),
                series.interval().stepSeconds(),
                series.kind().summarizedByHour(),
                points);
    }

    private static PointResponse pointOf(MetricPoint point) {
        return new PointResponse(point.at(), point.value());
    }
}
