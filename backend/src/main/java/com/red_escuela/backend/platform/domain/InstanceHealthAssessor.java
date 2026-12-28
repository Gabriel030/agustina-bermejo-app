package com.red_escuela.backend.platform.domain;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public record InstanceHealthAssessor(HealthThresholds thresholds) {

    private static final String NO_METRICS_REASON = "Versión sin reporte de métricas";

    public HealthAssessment assess(LocalDateTime lastSeenAt, Integer intervalSeconds, HealthReadings readings, LocalDateTime now) {
        if (lastSeenAt == null) {
            return HealthAssessment.of(HealthState.NEVER);
        }
        Duration silence = Duration.between(lastSeenAt, now);
        Optional<HealthAssessment> silent = assessSilence(silence, intervalSeconds);
        if (silent.isPresent()) {
            return silent.get();
        }
        if (readings.isEmpty()) {
            return HealthAssessment.of(HealthState.OK, NO_METRICS_REASON);
        }
        return assessReadings(readings, now);
    }

    private Optional<HealthAssessment> assessSilence(Duration silence, Integer intervalSeconds) {
        String reason = "Sin reporte hace " + silence.toMinutes() + " min";
        if (silence.compareTo(thresholds.offlineAfter()) > 0) {
            return Optional.of(HealthAssessment.of(HealthState.OFFLINE, reason));
        }
        Duration interval = Optional.ofNullable(intervalSeconds).map(Duration::ofSeconds).orElse(thresholds.defaultInterval());
        Duration staleAfter = interval.multipliedBy(thresholds.staleFactor());
        if (silence.compareTo(staleAfter) > 0) {
            return Optional.of(HealthAssessment.of(HealthState.STALE, reason));
        }
        return Optional.empty();
    }

    private HealthAssessment assessReadings(HealthReadings readings, LocalDateTime now) {
        List<HealthSignal> signals = new HealthSignals(thresholds).of(readings, now).stream()
                .sorted(Comparator.comparing(HealthSignal::level).reversed())
                .toList();
        HealthState worst = signals.stream().map(HealthSignal::level).max(Comparator.naturalOrder()).orElse(HealthState.OK);
        List<String> reasons = signals.stream().map(HealthSignal::reason).toList();
        List<HealthAreaAssessment> areas = Stream.of(HealthArea.values())
                .map(area -> HealthAreaAssessment.of(area, signals))
                .toList();
        return new HealthAssessment(worst, reasons, areas);
    }
}
