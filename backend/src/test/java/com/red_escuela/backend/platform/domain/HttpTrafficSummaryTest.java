package com.red_escuela.backend.platform.domain;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class HttpTrafficSummaryTest {

    private static Map<RequestCounter, Long> deltas(Object... keyValues) {
        Map<RequestCounter, Long> deltas = new HashMap<>();
        for (int index = 0; index < keyValues.length; index += 2) {
            deltas.put((RequestCounter) keyValues[index], ((Number) keyValues[index + 1]).longValue());
        }
        return deltas;
    }

    @Test
    void givenRequestsOfEveryClass_whenSummarized_thenTotalsAndClassesAreAdded() {
        Map<RequestCounter, Long> requests = deltas(
                new RequestCounter("GET", "/students/{id}", 2), 90,
                new RequestCounter("GET", "/students/{id}", 4), 3,
                new RequestCounter("POST", "/login", 3), 2,
                new RequestCounter("POST", "/login", 5), 1);

        InstanceMetricsReport.Http http = HttpTrafficSummary.summarize(requests, Map.of());

        assertThat(http.total()).isEqualTo(96);
        assertThat(http.status2xx()).isEqualTo(90);
        assertThat(http.status3xx()).isEqualTo(2);
        assertThat(http.status4xx()).isEqualTo(3);
        assertThat(http.status5xx()).isEqualTo(1);
        assertThat(http.p50Ms()).isNull();
        assertThat(http.p95Ms()).isNull();
        assertThat(http.p99Ms()).isNull();
        assertThat(http.topRoutes()).containsExactly(
                new InstanceMetricsReport.RouteTraffic("GET", "/students/{id}", 93, 3, 0, null),
                new InstanceMetricsReport.RouteTraffic("POST", "/login", 3, 0, 1, null));
    }

    @Test
    void givenMoreRoutesThanTheCap_whenSummarized_thenTheRestIsAddedUpInOtherRoutesPerMethod() {
        Map<RequestCounter, Long> requests = new HashMap<>();
        for (int index = 1; index <= 25; index++) {
            requests.put(new RequestCounter("GET", "/route" + index, 2), (long) (100 - index));
        }

        InstanceMetricsReport.Http http = HttpTrafficSummary.summarize(requests, Map.of());

        assertThat(http.topRoutes()).hasSize(HttpTrafficSummary.MAX_ROUTES);
        InstanceMetricsReport.RouteTraffic others = http.topRoutes().get(http.topRoutes().size() - 1);
        assertThat(others.route()).isEqualTo(HttpTrafficSummary.OTHER_ROUTES);
        assertThat(others.method()).isEqualTo("GET");
        assertThat(http.topRoutes().stream().mapToInt(InstanceMetricsReport.RouteTraffic::count).sum()).isEqualTo(http.total());
        assertThat(http.topRoutes().get(0).route()).isEqualTo("/route1");
    }

    @Test
    void givenARouteOrMethodThatTheReportRejects_whenSummarized_thenItIsDroppedFromRoutesButStillCounted() {
        Map<RequestCounter, Long> requests = deltas(
                new RequestCounter("GET", "/search?q=maria", 2), 5,
                new RequestCounter("TRACE", "/ok", 2), 7,
                new RequestCounter("GET", "/x".repeat(150), 2), 9,
                new RequestCounter("GET", "/ok", 2), 1);

        InstanceMetricsReport.Http http = HttpTrafficSummary.summarize(requests, Map.of());

        assertThat(http.total()).isEqualTo(22);
        assertThat(http.topRoutes()).containsExactly(new InstanceMetricsReport.RouteTraffic("GET", "/ok", 1, 0, 0, null));
    }

    @Test
    void givenMoreErrorCodesThanTheCap_whenSummarized_thenOnlyTheTenBusiestValidOnesRemain() {
        Map<ErrorCounter, Long> errors = new HashMap<>();
        for (int index = 1; index <= 12; index++) {
            errors.put(new ErrorCounter(400, "CODE_" + index), (long) index);
        }
        errors.put(new ErrorCounter(400, "bad code"), 999L);
        errors.put(new ErrorCounter(422, "ZERO"), 0L);

        InstanceMetricsReport.Http http = HttpTrafficSummary.summarize(Map.of(), errors);

        assertThat(http.topErrorCodes()).hasSize(HttpTrafficSummary.MAX_ERROR_CODES);
        assertThat(http.topErrorCodes().get(0)).isEqualTo(new InstanceMetricsReport.ErrorCodeCount(400, "CODE_12", 12));
        assertThat(http.topErrorCodes()).noneMatch(error -> error.code().equals("bad code") || error.code().equals("ZERO"));
    }

    @Test
    void givenNoRequestCounts_whenSummarizedWithoutThem_thenOnlyErrorCodesRemain() {
        InstanceMetricsReport.Http http = HttpTrafficSummary.withoutRequestCounts(Map.of(new ErrorCounter(409, "DUPLICATE"), 2L));

        assertThat(http.total()).isNull();
        assertThat(http.topRoutes()).isEmpty();
        assertThat(http.topErrorCodes()).isEqualTo(List.of(new InstanceMetricsReport.ErrorCodeCount(409, "DUPLICATE", 2)));
    }
}
