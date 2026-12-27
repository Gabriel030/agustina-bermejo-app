package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.shared.domain.Percentage;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class InstanceAvailability {

    private InstanceAvailability() {
    }

    public static Optional<Percentage> over(HealthState stateAtStart, List<HealthEvent> eventsAscending, LocalDateTime from, LocalDateTime to) {
        long observedSeconds = 0;
        long offlineSeconds = 0;
        HealthState state = stateAtStart;
        LocalDateTime cursor = from;
        for (HealthEvent event : eventsAscending) {
            long seconds = secondsBetween(cursor, event.at());
            observedSeconds += observed(state, seconds);
            offlineSeconds += offline(state, seconds);
            state = event.toState();
            cursor = event.at();
        }
        long lastSeconds = secondsBetween(cursor, to);
        observedSeconds += observed(state, lastSeconds);
        offlineSeconds += offline(state, lastSeconds);
        return Percentage.ratio(observedSeconds - offlineSeconds, observedSeconds);
    }

    private static long secondsBetween(LocalDateTime start, LocalDateTime end) {
        return Math.max(Duration.between(start, end).toSeconds(), 0L);
    }

    private static long observed(HealthState state, long seconds) {
        if (state == null || state == HealthState.NEVER) {
            return 0;
        }
        return seconds;
    }

    private static long offline(HealthState state, long seconds) {
        if (state == HealthState.OFFLINE) {
            return seconds;
        }
        return 0;
    }
}
