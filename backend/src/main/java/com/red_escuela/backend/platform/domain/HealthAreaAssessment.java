package com.red_escuela.backend.platform.domain;

import java.util.Comparator;
import java.util.List;

public record HealthAreaAssessment(HealthArea area, HealthState state, List<String> reasons) {

    public HealthAreaAssessment {
        reasons = List.copyOf(reasons);
    }

    public static HealthAreaAssessment of(HealthArea area, List<HealthSignal> signals) {
        List<HealthSignal> ofArea = signals.stream()
                .filter(signal -> signal.area() == area)
                .sorted(Comparator.comparing(HealthSignal::level).reversed())
                .toList();
        HealthState worst = ofArea.stream().map(HealthSignal::level).max(Comparator.naturalOrder()).orElse(HealthState.OK);
        List<String> reasons = ofArea.stream().map(HealthSignal::reason).toList();
        return new HealthAreaAssessment(area, worst, reasons);
    }
}
