package com.red_escuela.backend.platform.domain;

import java.util.Optional;

public record CpuTicks(long total, long idle) {

    public boolean droppedSince(CpuTicks previous) {
        return total < previous.total || idle < previous.idle;
    }

    public Optional<Double> busyPercentSince(CpuTicks previous) {
        long totalDelta = total - previous.total;
        long idleDelta = idle - previous.idle;
        if (droppedSince(previous) || totalDelta == 0) {
            return Optional.empty();
        }
        double busyPercent = 100.0 * (totalDelta - idleDelta) / totalDelta;
        double boundedPercent = Math.max(0.0, Math.min(100.0, busyPercent));
        return Optional.of(Math.round(boundedPercent * 100.0) / 100.0);
    }
}
