package com.red_escuela.backend.platform.domain;

public record RouteTrafficRow(String method, String route, long count, long errors4xx, long errors5xx, Integer p95Ms) {

    public long errors() {
        return errors4xx + errors5xx;
    }

    public boolean isOtherRoutes() {
        return HttpTrafficSummary.OTHER_ROUTES.equals(route);
    }

    RouteTrafficRow plus(InstanceMetricsReport.RouteTraffic traffic) {
        return new RouteTrafficRow(
                method,
                route,
                count + valueOf(traffic.count()),
                errors4xx + valueOf(traffic.errors4xx()),
                errors5xx + valueOf(traffic.errors5xx()),
                worstOf(p95Ms, traffic.p95Ms()));
    }

    static RouteTrafficRow of(InstanceMetricsReport.RouteTraffic traffic) {
        return new RouteTrafficRow(
                traffic.method(),
                traffic.route(),
                valueOf(traffic.count()),
                valueOf(traffic.errors4xx()),
                valueOf(traffic.errors5xx()),
                traffic.p95Ms());
    }

    String key() {
        return method + " " + route;
    }

    private static long valueOf(Integer count) {
        return count == null ? 0 : count;
    }

    private static Integer worstOf(Integer first, Integer second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        return Math.max(first, second);
    }
}
