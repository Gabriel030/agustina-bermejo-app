package com.red_escuela.backend.platform.domain;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public record RouteTrafficTable(List<RouteTrafficRow> rows) {

    public RouteTrafficTable {
        rows = List.copyOf(rows);
    }

    public static RouteTrafficTable of(List<List<InstanceMetricsReport.RouteTraffic>> reports, RouteSort sort, int limit) {
        Map<String, RouteTrafficRow> rowsByRoute = new LinkedHashMap<>();
        reports.stream()
                .flatMap(Collection::stream)
                .forEach(traffic -> accumulate(rowsByRoute, traffic));
        List<RouteTrafficRow> named = rowsByRoute.values().stream()
                .filter(row -> !row.isOtherRoutes())
                .sorted(sort.comparator())
                .limit(limit)
                .toList();
        List<RouteTrafficRow> others = rowsByRoute.values().stream().filter(RouteTrafficRow::isOtherRoutes).toList();
        return new RouteTrafficTable(Stream.concat(named.stream(), others.stream()).toList());
    }

    private static void accumulate(Map<String, RouteTrafficRow> rowsByRoute, InstanceMetricsReport.RouteTraffic traffic) {
        RouteTrafficRow first = RouteTrafficRow.of(traffic);
        rowsByRoute.merge(first.key(), first, (existing, ignored) -> existing.plus(traffic));
    }
}
