package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.InstanceRoutesView;
import com.red_escuela.backend.platform.domain.RouteTrafficRow;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.lang.Nullable;

import java.time.LocalDateTime;
import java.util.List;

public record InstanceRoutesResponse(LocalDateTime from, LocalDateTime to, List<RouteTrafficRowResponse> routes) {

    public record RouteTrafficRowResponse(
            String method,
            String route,
            long count,
            long errors4xx,
            long errors5xx,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true) @Nullable Integer p95Ms) {
    }

    public static InstanceRoutesResponse of(InstanceRoutesView view) {
        List<RouteTrafficRowResponse> routes = view.table().rows().stream().map(InstanceRoutesResponse::routeOf).toList();
        return new InstanceRoutesResponse(view.from(), view.to(), routes);
    }

    private static RouteTrafficRowResponse routeOf(RouteTrafficRow row) {
        return new RouteTrafficRowResponse(row.method(), row.route(), row.count(), row.errors4xx(), row.errors5xx(), row.p95Ms());
    }
}
