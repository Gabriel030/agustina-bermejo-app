package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.exception.InvalidMetricsRangeException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;

public record MetricsInterval(LocalDateTime from, LocalDateTime to, int stepSeconds) {

    public static final int MAX_POINTS = 300;
    private static final int MINUTE_SECONDS = 60;

    public MetricsInterval {
        if (!from.isBefore(to)) {
            throw InvalidMetricsRangeException.of("'from' tiene que ser anterior a 'to'");
        }
        if (stepSeconds < 1) {
            throw InvalidMetricsRangeException.of("el paso tiene que ser de al menos 1 segundo");
        }
        if (pointCount(from, to, stepSeconds) > MAX_POINTS) {
            throw InvalidMetricsRangeException.of("el rango tiene más de " + MAX_POINTS + " puntos");
        }
    }

    public static MetricsInterval of(LocalDateTime from, LocalDateTime to, int stepSeconds) {
        return new MetricsInterval(from, to, stepSeconds);
    }

    public static MetricsInterval withDefaultStep(LocalDateTime from, LocalDateTime to) {
        long rangeSeconds = Duration.between(from, to).toSeconds();
        long minimumStep = Math.ceilDiv(rangeSeconds, MAX_POINTS);
        long wholeMinutes = Math.ceilDiv(minimumStep, MINUTE_SECONDS) * MINUTE_SECONDS;
        return new MetricsInterval(from, to, (int) Math.max(wholeMinutes, MINUTE_SECONDS));
    }

    public List<LocalDateTime> buckets() {
        long count = pointCount(from, to, stepSeconds);
        return LongStream.range(0, count).mapToObj(index -> from.plusSeconds(index * stepSeconds)).toList();
    }

    public Optional<LocalDateTime> bucketStartOf(LocalDateTime at) {
        if (at.isBefore(from) || !at.isBefore(to)) {
            return Optional.empty();
        }
        long elapsed = Duration.between(from, at).toSeconds();
        return Optional.of(from.plusSeconds(elapsed / stepSeconds * stepSeconds));
    }

    private static long pointCount(LocalDateTime from, LocalDateTime to, int stepSeconds) {
        return Math.ceilDiv(Duration.between(from, to).toSeconds(), stepSeconds);
    }
}
