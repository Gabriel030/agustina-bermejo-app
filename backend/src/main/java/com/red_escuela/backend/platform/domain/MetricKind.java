package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.exception.UnknownMetricException;
import com.red_escuela.backend.shared.domain.Percentage;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Function;

public enum MetricKind {
    REQUESTS("requests", MetricUnit.COUNT, MetricAggregation.SUM, true, sample -> decimalOf(sample.requests())),
    ERRORS_4XX("errors4xx", MetricUnit.COUNT, MetricAggregation.SUM, true, sample -> decimalOf(sample.clientErrors())),
    ERRORS_5XX("errors5xx", MetricUnit.COUNT, MetricAggregation.SUM, true, sample -> decimalOf(sample.serverErrors())),
    LATENCY_P95("latencyP95", MetricUnit.MILLISECONDS, MetricAggregation.MAX, true, sample -> decimalOf(sample.latencyP95Ms())),
    HOST_CPU("hostCpu", MetricUnit.PERCENT, MetricAggregation.AVERAGE, true, sample -> pointsOf(sample.hostCpu())),
    HOST_MEMORY("hostMemory", MetricUnit.PERCENT, MetricAggregation.MAX, true, sample -> pointsOf(sample.memoryUsed())),
    HOST_DISK("hostDisk", MetricUnit.PERCENT, MetricAggregation.MAX, true, sample -> pointsOf(sample.diskUsed())),
    HEAP("heap", MetricUnit.PERCENT, MetricAggregation.MAX, false, sample -> pointsOf(sample.heapUsed())),
    POOL("pool", MetricUnit.COUNT, MetricAggregation.MAX, true, sample -> decimalOf(sample.poolActive())),
    DB_SIZE("dbSize", MetricUnit.BYTES, MetricAggregation.MAX, false, sample -> decimalOf(sample.dbSizeBytes())),
    DB_CONNECTIONS("dbConnections", MetricUnit.COUNT, MetricAggregation.MAX, false, sample -> decimalOf(sample.dbConnections()));

    private final String publicName;
    private final MetricUnit unit;
    private final MetricAggregation aggregation;
    private final boolean summarizedByHour;
    private final Function<MetricSample, Optional<BigDecimal>> measure;

    MetricKind(
            String publicName,
            MetricUnit unit,
            MetricAggregation aggregation,
            boolean summarizedByHour,
            Function<MetricSample, Optional<BigDecimal>> measure) {
        this.publicName = publicName;
        this.unit = unit;
        this.aggregation = aggregation;
        this.summarizedByHour = summarizedByHour;
        this.measure = measure;
    }

    public static MetricKind parse(String name) {
        return Arrays.stream(values())
                .filter(kind -> kind.publicName.equals(name))
                .findFirst()
                .orElseThrow(() -> UnknownMetricException.of(name));
    }

    public String publicName() {
        return publicName;
    }

    public MetricUnit unit() {
        return unit;
    }

    public boolean summarizedByHour() {
        return summarizedByHour;
    }

    public Optional<BigDecimal> measure(MetricSample sample) {
        return measure.apply(sample);
    }

    MetricAggregation aggregation() {
        return aggregation;
    }

    private static Optional<BigDecimal> decimalOf(Number number) {
        return Optional.ofNullable(number).map(value -> new BigDecimal(value.toString()));
    }

    private static Optional<BigDecimal> pointsOf(Percentage percentage) {
        return Optional.ofNullable(percentage).map(Percentage::points);
    }
}
