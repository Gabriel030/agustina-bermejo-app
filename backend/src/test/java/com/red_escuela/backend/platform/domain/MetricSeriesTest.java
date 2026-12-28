package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MetricSeriesTest {

    private static final LocalDateTime FROM = LocalDateTime.of(2026, 12, 20, 10, 0);
    private static final MetricsInterval FIFTEEN_MINUTES = MetricsInterval.of(FROM, FROM.plusMinutes(15), 300);

    private static MetricSample requests(int minute, long requests) {
        return MetricSample.builder().at(FROM.plusMinutes(minute)).weight(1).requests(requests).build();
    }

    private static MetricSample cpu(int minute, int weight, String points) {
        return MetricSample.builder().at(FROM.plusMinutes(minute)).weight(weight).hostCpu(Percentage.ofPoints(new BigDecimal(points))).build();
    }

    private static List<BigDecimal> valuesOf(MetricSeries series) {
        return series.points().stream().map(MetricPoint::value).toList();
    }

    @Test
    void givenSamplesInTheSameBucket_whenRequestsAreBuilt_thenTheyAreSummed() {
        MetricSeries series = MetricSeries.build(MetricKind.REQUESTS, FIFTEEN_MINUTES, List.of(requests(1, 10), requests(4, 5), requests(6, 7)));

        assertThat(series.points()).extracting(MetricPoint::at).containsExactly(FROM, FROM.plusMinutes(5), FROM.plusMinutes(10));
        assertThat(valuesOf(series)).usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .containsExactly(new BigDecimal("15"), new BigDecimal("7"), null);
    }

    @Test
    void givenABucketWithoutSamples_whenBuilt_thenItsValueIsNullAndNothingIsInvented() {
        MetricSeries series = MetricSeries.build(MetricKind.REQUESTS, FIFTEEN_MINUTES, List.of(requests(11, 3)));

        assertThat(valuesOf(series).subList(0, 2)).containsOnlyNulls();
        assertThat(series.points()).hasSize(3);
    }

    @Test
    void givenNoSamples_whenBuilt_thenEveryPointIsNull() {
        MetricSeries series = MetricSeries.build(MetricKind.REQUESTS, FIFTEEN_MINUTES, List.of());

        assertThat(valuesOf(series)).containsOnlyNulls();
        assertThat(series.hasValues()).isFalse();
    }

    @Test
    void givenSamplesOfDifferentWeight_whenCpuIsBuilt_thenTheAverageIsWeighted() {
        MetricSeries series = MetricSeries.build(MetricKind.HOST_CPU, FIFTEEN_MINUTES, List.of(cpu(1, 1, "10"), cpu(2, 3, "50")));

        assertThat(valuesOf(series).get(0)).isEqualByComparingTo("40.00");
    }

    @Test
    void givenSamplesInTheSameBucket_whenLatencyIsBuilt_thenTheMaximumIsKept() {
        MetricSample low = MetricSample.builder().at(FROM.plusMinutes(1)).weight(1).latencyP95Ms(120).build();
        MetricSample high = MetricSample.builder().at(FROM.plusMinutes(2)).weight(1).latencyP95Ms(900).build();

        MetricSeries series = MetricSeries.build(MetricKind.LATENCY_P95, FIFTEEN_MINUTES, List.of(low, high));

        assertThat(valuesOf(series).get(0)).isEqualByComparingTo("900");
        assertThat(series.hasValues()).isTrue();
    }

    @Test
    void givenSamplesOutsideTheInterval_whenBuilt_thenTheyAreIgnored() {
        MetricSeries series = MetricSeries.build(MetricKind.REQUESTS, FIFTEEN_MINUTES, List.of(requests(-1, 99), requests(15, 99)));

        assertThat(series.hasValues()).isFalse();
    }
}
