package com.red_escuela.backend.platform.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InstanceAvailabilityTest {

    private static final LocalDateTime FROM = LocalDateTime.of(2026, 12, 20, 0, 0, 0);
    private static final LocalDateTime TO = FROM.plusHours(10);

    private static HealthEvent event(HealthState from, HealthState to, int hoursAfterStart) {
        return new HealthEvent(from, to, FROM.plusHours(hoursAfterStart), List.of());
    }

    @Test
    void noHistoryHasNoAvailability() {
        assertThat(InstanceAvailability.over(null, List.of(), FROM, TO)).isEmpty();
    }

    @Test
    void alwaysOkIsFullyAvailable() {
        assertThat(InstanceAvailability.over(HealthState.OK, List.of(), FROM, TO).orElseThrow().points()).isEqualByComparingTo("100");
    }

    @Test
    void offlineTimeIsSubtractedFromTheObservedTime() {
        List<HealthEvent> events = List.of(
                event(HealthState.OK, HealthState.OFFLINE, 2),
                event(HealthState.OFFLINE, HealthState.OK, 4));

        assertThat(InstanceAvailability.over(HealthState.OK, events, FROM, TO).orElseThrow().points()).isEqualByComparingTo("80");
    }

    @Test
    void timeBeforeTheFirstEventIsNotObserved() {
        List<HealthEvent> events = List.of(
                event(null, HealthState.OK, 5),
                event(HealthState.OK, HealthState.OFFLINE, 7));

        assertThat(InstanceAvailability.over(null, events, FROM, TO).orElseThrow().points()).isEqualByComparingTo("40");
    }

    @Test
    void neverReportedTimeIsNotObserved() {
        List<HealthEvent> events = List.of(event(HealthState.NEVER, HealthState.OK, 5));

        assertThat(InstanceAvailability.over(HealthState.NEVER, events, FROM, TO).orElseThrow().points()).isEqualByComparingTo("100");
    }

    @Test
    void degradedStatesStillCountAsAvailable() {
        List<HealthEvent> events = List.of(event(HealthState.OK, HealthState.STALE, 5));

        assertThat(InstanceAvailability.over(HealthState.OK, events, FROM, TO).orElseThrow().points()).isEqualByComparingTo("100");
    }
}
