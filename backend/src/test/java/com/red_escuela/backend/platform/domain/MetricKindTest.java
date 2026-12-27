package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.exception.UnknownMetricException;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MetricKindTest {

    private static final LocalDateTime AT = LocalDateTime.of(2026, 12, 20, 10, 0);

    @Test
    void givenEveryPublicName_whenParsed_thenItsKindIsReturned() {
        assertThat(MetricKind.parse("requests")).isEqualTo(MetricKind.REQUESTS);
        assertThat(MetricKind.parse("errors4xx")).isEqualTo(MetricKind.ERRORS_4XX);
        assertThat(MetricKind.parse("errors5xx")).isEqualTo(MetricKind.ERRORS_5XX);
        assertThat(MetricKind.parse("latencyP95")).isEqualTo(MetricKind.LATENCY_P95);
        assertThat(MetricKind.parse("hostCpu")).isEqualTo(MetricKind.HOST_CPU);
        assertThat(MetricKind.parse("hostMemory")).isEqualTo(MetricKind.HOST_MEMORY);
        assertThat(MetricKind.parse("hostDisk")).isEqualTo(MetricKind.HOST_DISK);
        assertThat(MetricKind.parse("heap")).isEqualTo(MetricKind.HEAP);
        assertThat(MetricKind.parse("pool")).isEqualTo(MetricKind.POOL);
        assertThat(MetricKind.parse("dbSize")).isEqualTo(MetricKind.DB_SIZE);
        assertThat(MetricKind.parse("dbConnections")).isEqualTo(MetricKind.DB_CONNECTIONS);
    }

    @Test
    void givenAnUnknownName_whenParsed_thenItIsRejected() {
        assertThatThrownBy(() -> MetricKind.parse("gpu")).isInstanceOf(UnknownMetricException.class);
        assertThatThrownBy(() -> MetricKind.parse(null)).isInstanceOf(UnknownMetricException.class);
    }

    @Test
    void givenAPercentageMetric_whenMeasured_thenThePointsAreReturned() {
        MetricSample sample = MetricSample.builder().at(AT).weight(1).hostCpu(Percentage.ofPoints(new BigDecimal("23.40"))).build();

        assertThat(MetricKind.HOST_CPU.measure(sample)).hasValueSatisfying(value -> assertThat(value).isEqualByComparingTo("23.40"));
        assertThat(MetricKind.HOST_CPU.unit()).isEqualTo(MetricUnit.PERCENT);
    }

    @Test
    void givenASampleWithoutTheMeasure_whenMeasured_thenNothingIsReturned() {
        MetricSample sample = MetricSample.builder().at(AT).weight(1).build();

        assertThat(MetricKind.REQUESTS.measure(sample)).isEmpty();
        assertThat(MetricKind.HEAP.measure(sample)).isEmpty();
    }

    @Test
    void givenOnlyTheCountersAndLatencyAndCpuAndMemoryAndDiskAndPool_whenAskedForTheHourlySummary_thenTheyAreCovered() {
        assertThat(MetricKind.REQUESTS.summarizedByHour()).isTrue();
        assertThat(MetricKind.LATENCY_P95.summarizedByHour()).isTrue();
        assertThat(MetricKind.HOST_MEMORY.summarizedByHour()).isTrue();
        assertThat(MetricKind.POOL.summarizedByHour()).isTrue();
        assertThat(MetricKind.HEAP.summarizedByHour()).isFalse();
        assertThat(MetricKind.DB_SIZE.summarizedByHour()).isFalse();
        assertThat(MetricKind.DB_CONNECTIONS.summarizedByHour()).isFalse();
    }
}
