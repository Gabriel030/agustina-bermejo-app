package com.red_escuela.backend.platform.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class HttpTrafficSummary {

    public static final String OTHER_ROUTES = "(otras)";
    public static final int MAX_ROUTES = 20;
    public static final int MAX_ERROR_CODES = 10;

    private static final Comparator<InstanceMetricsReport.RouteTraffic> BUSIEST_FIRST = Comparator
            .comparing(InstanceMetricsReport.RouteTraffic::count, Comparator.reverseOrder())
            .thenComparing(InstanceMetricsReport.RouteTraffic::method)
            .thenComparing(InstanceMetricsReport.RouteTraffic::route);

    private HttpTrafficSummary() {
    }

    public static InstanceMetricsReport.Http summarize(Map<RequestCounter, Long> requestDeltas, Map<ErrorCounter, Long> errorDeltas) {
        long status2xx = countOfClass(requestDeltas, 2);
        long status3xx = countOfClass(requestDeltas, 3);
        long status4xx = countOfClass(requestDeltas, 4);
        long status5xx = countOfClass(requestDeltas, 5);
        long total = status2xx + status3xx + status4xx + status5xx;
        return new InstanceMetricsReport.Http(
                clamp(total), clamp(status2xx), clamp(status3xx), clamp(status4xx), clamp(status5xx),
                null, null, null,
                topRoutes(requestDeltas),
                topErrorCodes(errorDeltas));
    }

    public static InstanceMetricsReport.Http withoutRequestCounts(Map<ErrorCounter, Long> errorDeltas) {
        return new InstanceMetricsReport.Http(null, null, null, null, null, null, null, null, List.of(), topErrorCodes(errorDeltas));
    }

    private static long countOfClass(Map<RequestCounter, Long> requestDeltas, int statusClass) {
        return requestDeltas.entrySet().stream()
                .filter(entry -> entry.getKey().statusClass() == statusClass)
                .mapToLong(Map.Entry::getValue)
                .sum();
    }

    private static List<InstanceMetricsReport.RouteTraffic> topRoutes(Map<RequestCounter, Long> requestDeltas) {
        Map<String, List<Map.Entry<RequestCounter, Long>>> byRoute = requestDeltas.entrySet().stream()
                .filter(entry -> entry.getKey().isReportableRoute())
                .filter(entry -> entry.getKey().statusClass() >= 2 && entry.getKey().statusClass() <= 5)
                .collect(Collectors.groupingBy(entry -> entry.getKey().method() + " " + entry.getKey().route()));
        List<InstanceMetricsReport.RouteTraffic> busiestFirst = byRoute.values().stream()
                .map(HttpTrafficSummary::routeTraffic)
                .filter(route -> route.count() > 0)
                .sorted(BUSIEST_FIRST)
                .toList();
        int keep = routesToKeep(busiestFirst);
        List<InstanceMetricsReport.RouteTraffic> routes = new ArrayList<>(busiestFirst.subList(0, keep));
        routes.addAll(otherRoutes(busiestFirst.subList(keep, busiestFirst.size())));
        return routes;
    }

    private static int routesToKeep(List<InstanceMetricsReport.RouteTraffic> busiestFirst) {
        for (int keep = Math.min(MAX_ROUTES, busiestFirst.size()); keep > 0; keep--) {
            long methodsInRest = busiestFirst.subList(keep, busiestFirst.size()).stream()
                    .map(InstanceMetricsReport.RouteTraffic::method).distinct().count();
            if (keep + methodsInRest <= MAX_ROUTES) {
                return keep;
            }
        }
        return 0;
    }

    private static InstanceMetricsReport.RouteTraffic routeTraffic(List<Map.Entry<RequestCounter, Long>> counters) {
        RequestCounter first = counters.get(0).getKey();
        long count = counters.stream().mapToLong(Map.Entry::getValue).sum();
        long errors4xx = countOfStatusClass(counters, 4);
        long errors5xx = countOfStatusClass(counters, 5);
        return new InstanceMetricsReport.RouteTraffic(first.method(), first.route(), clamp(count), clamp(errors4xx), clamp(errors5xx), null);
    }

    private static long countOfStatusClass(List<Map.Entry<RequestCounter, Long>> counters, int statusClass) {
        return counters.stream()
                .filter(entry -> entry.getKey().statusClass() == statusClass)
                .mapToLong(Map.Entry::getValue)
                .sum();
    }

    private static List<InstanceMetricsReport.RouteTraffic> otherRoutes(List<InstanceMetricsReport.RouteTraffic> rest) {
        return rest.stream()
                .collect(Collectors.groupingBy(InstanceMetricsReport.RouteTraffic::method))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> mergedOtherRoutes(entry.getKey(), entry.getValue()))
                .toList();
    }

    private static InstanceMetricsReport.RouteTraffic mergedOtherRoutes(String method, List<InstanceMetricsReport.RouteTraffic> routes) {
        long count = routes.stream().mapToLong(InstanceMetricsReport.RouteTraffic::count).sum();
        long errors4xx = routes.stream().mapToLong(InstanceMetricsReport.RouteTraffic::errors4xx).sum();
        long errors5xx = routes.stream().mapToLong(InstanceMetricsReport.RouteTraffic::errors5xx).sum();
        return new InstanceMetricsReport.RouteTraffic(method, OTHER_ROUTES, clamp(count), clamp(errors4xx), clamp(errors5xx), null);
    }

    private static List<InstanceMetricsReport.ErrorCodeCount> topErrorCodes(Map<ErrorCounter, Long> errorDeltas) {
        return errorDeltas.entrySet().stream()
                .filter(entry -> entry.getKey().isReportable() && entry.getValue() > 0)
                .sorted(Map.Entry.<ErrorCounter, Long>comparingByValue().reversed()
                        .thenComparing(entry -> entry.getKey().status())
                        .thenComparing(entry -> entry.getKey().code()))
                .limit(MAX_ERROR_CODES)
                .map(entry -> new InstanceMetricsReport.ErrorCodeCount(entry.getKey().status(), entry.getKey().code(), clamp(entry.getValue())))
                .toList();
    }

    private static int clamp(long value) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, value));
    }
}
