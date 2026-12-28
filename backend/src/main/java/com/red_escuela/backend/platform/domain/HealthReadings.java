package com.red_escuela.backend.platform.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import com.red_escuela.backend.shared.domain.Percentage;

public record HealthReadings(List<HealthReading> newestFirst) {

    public HealthReadings {
        newestFirst = List.copyOf(newestFirst);
    }

    public static HealthReadings none() {
        return new HealthReadings(List.of());
    }

    public boolean isEmpty() {
        return newestFirst.isEmpty();
    }

    public HealthReading latest() {
        return newestFirst.get(0);
    }

    public List<HealthReading> within(Duration span) {
        HealthReading latest = latest();
        return newestFirst.stream()
                .filter(reading -> !reading.sampledAt().isBefore(latest.sampledAt().minus(span)))
                .toList();
    }

    public boolean sustained(Duration span, Predicate<HealthReading> condition) {
        List<HealthReading> window = within(span);
        if (window.size() < 2 || !window.stream().allMatch(condition)) {
            return false;
        }
        HealthReading earliest = window.get(window.size() - 1);
        Duration covered = Duration.between(earliest.sampledAt(), latest().sampledAt());
        Duration tolerance = Duration.ofSeconds(latest().windowSeconds());
        return covered.plus(tolerance).compareTo(span) >= 0;
    }

    public boolean lackingInTheLast(int reports, Predicate<HealthReading> lacks) {
        return newestFirst.size() >= reports && newestFirst.stream().limit(reports).allMatch(lacks);
    }

    public Optional<BigDecimal> averagePointsWithin(Duration span, Function<HealthReading, Percentage> measure) {
        List<BigDecimal> points = within(span).stream()
                .map(measure)
                .filter(Objects::nonNull)
                .map(Percentage::points)
                .toList();
        if (points.isEmpty()) {
            return Optional.empty();
        }
        BigDecimal sum = points.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return Optional.of(sum.divide(BigDecimal.valueOf(points.size()), 2, RoundingMode.HALF_UP));
    }

    public int restartsWithin(Duration span) {
        List<HealthReading> window = within(span);
        return (int) IntStream.range(0, window.size() - 1)
                .filter(index -> uptimeWentBack(window.get(index + 1), window.get(index)))
                .count();
    }

    private static boolean uptimeWentBack(HealthReading older, HealthReading newer) {
        Long olderUptime = older.processUptimeSeconds();
        Long newerUptime = newer.processUptimeSeconds();
        return olderUptime != null && newerUptime != null && newerUptime < olderUptime;
    }
}
