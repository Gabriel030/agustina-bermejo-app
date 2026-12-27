package com.red_escuela.backend.platform.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RouteTrafficTableTest {

    private static InstanceMetricsReport.RouteTraffic route(String method, String route, int count, int errors4xx, int errors5xx, Integer p95Ms) {
        return new InstanceMetricsReport.RouteTraffic(method, route, count, errors4xx, errors5xx, p95Ms);
    }

    private static List<List<InstanceMetricsReport.RouteTraffic>> reports() {
        return List.of(
                List.of(route("GET", "/students/{id}", 100, 2, 0, 180), route("POST", "/auth/login", 20, 15, 0, 420)),
                List.of(route("GET", "/students/{id}", 50, 1, 1, 300), route("GET", "/reports", 5, 0, 0, null)));
    }

    @Test
    void givenTheSameRouteInManyReports_whenTabulated_thenCountsAreSummedAndP95IsTheWorst() {
        List<RouteTrafficRow> rows = RouteTrafficTable.of(reports(), RouteSort.COUNT, 20).rows();

        RouteTrafficRow students = rows.get(0);
        assertThat(students.method()).isEqualTo("GET");
        assertThat(students.route()).isEqualTo("/students/{id}");
        assertThat(students.count()).isEqualTo(150);
        assertThat(students.errors4xx()).isEqualTo(3);
        assertThat(students.errors5xx()).isEqualTo(1);
        assertThat(students.p95Ms()).isEqualTo(300);
    }

    @Test
    void givenSortByP95_whenTabulated_thenTheSlowestIsFirstAndUnknownLatencyIsLast() {
        List<RouteTrafficRow> rows = RouteTrafficTable.of(reports(), RouteSort.P95, 20).rows();

        assertThat(rows).extracting(RouteTrafficRow::route).containsExactly("/auth/login", "/students/{id}", "/reports");
    }

    @Test
    void givenSortByErrors_whenTabulated_thenTheOnesWithMoreClientAndServerErrorsAreFirst() {
        List<RouteTrafficRow> rows = RouteTrafficTable.of(reports(), RouteSort.ERRORS, 20).rows();

        assertThat(rows).extracting(RouteTrafficRow::route).containsExactly("/auth/login", "/students/{id}", "/reports");
    }

    @Test
    void givenALimit_whenTabulated_thenOnlyTheFirstRowsAreKept() {
        assertThat(RouteTrafficTable.of(reports(), RouteSort.COUNT, 1).rows()).hasSize(1);
    }

    @Test
    void givenTheOtherRoutesBucket_whenTabulated_thenItIsAlwaysLast() {
        List<List<InstanceMetricsReport.RouteTraffic>> withOthers = List.of(
                List.of(route("GET", "/a", 10, 0, 0, 10), route("", HttpTrafficSummary.OTHER_ROUTES, 9000, 0, 0, null)));

        List<RouteTrafficRow> rows = RouteTrafficTable.of(withOthers, RouteSort.COUNT, 20).rows();

        assertThat(rows).extracting(RouteTrafficRow::route).containsExactly("/a", HttpTrafficSummary.OTHER_ROUTES);
    }

    @Test
    void givenNoReports_whenTabulated_thenThereAreNoRows() {
        assertThat(RouteTrafficTable.of(List.of(), RouteSort.P95, 20).rows()).isEmpty();
    }

    @Test
    void givenASortName_whenParsed_thenItsSortIsReturned() {
        assertThat(RouteSort.parse("p95")).isEqualTo(RouteSort.P95);
        assertThat(RouteSort.parse("errors")).isEqualTo(RouteSort.ERRORS);
        assertThat(RouteSort.parse("count")).isEqualTo(RouteSort.COUNT);
    }
}
