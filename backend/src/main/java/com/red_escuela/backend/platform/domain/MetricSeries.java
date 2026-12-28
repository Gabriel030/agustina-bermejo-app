package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.domain.MetricAggregation.WeightedValue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public record MetricSeries(MetricKind kind, MetricsInterval interval, List<MetricPoint> points) {

    public MetricSeries {
        points = List.copyOf(points);
    }

    public static MetricSeries build(MetricKind kind, MetricsInterval interval, List<MetricSample> samples) {
        Map<LocalDateTime, List<WeightedValue>> valuesByBucket = samples.stream()
                .flatMap(sample -> weightedValueOf(kind, interval, sample).stream())
                .collect(Collectors.groupingBy(BucketedValue::bucketStart, Collectors.mapping(BucketedValue::weightedValue, Collectors.toList())));
        List<MetricPoint> points = interval.buckets().stream()
                .map(bucketStart -> pointOf(kind, bucketStart, valuesByBucket.get(bucketStart)))
                .toList();
        return new MetricSeries(kind, interval, points);
    }

    public boolean hasValues() {
        return points.stream().map(MetricPoint::value).anyMatch(Objects::nonNull);
    }

    private static Optional<BucketedValue> weightedValueOf(MetricKind kind, MetricsInterval interval, MetricSample sample) {
        Optional<LocalDateTime> bucketStart = interval.bucketStartOf(sample.at());
        Optional<BigDecimal> value = kind.measure(sample);
        if (bucketStart.isEmpty() || value.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new BucketedValue(bucketStart.get(), new WeightedValue(value.get(), sample.weight())));
    }

    private static MetricPoint pointOf(MetricKind kind, LocalDateTime bucketStart, List<WeightedValue> values) {
        if (values == null) {
            return new MetricPoint(bucketStart, null);
        }
        return new MetricPoint(bucketStart, kind.aggregation().combine(values).orElse(null));
    }

    private record BucketedValue(LocalDateTime bucketStart, WeightedValue weightedValue) {
    }
}
