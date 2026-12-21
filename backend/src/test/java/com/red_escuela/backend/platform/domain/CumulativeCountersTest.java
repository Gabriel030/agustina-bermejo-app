package com.red_escuela.backend.platform.domain;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CumulativeCountersTest {

    @Test
    void givenTwoReadings_whenDeltaIsTaken_thenOnlyTheNewCountsRemain() {
        CumulativeCounters<String> previous = new CumulativeCounters<>(Map.of("a", 10L, "b", 5L));
        CumulativeCounters<String> current = new CumulativeCounters<>(Map.of("a", 14L, "b", 5L, "c", 2L));

        assertThat(current.deltaSince(previous)).containsEntry("a", 4L).containsEntry("b", 0L).containsEntry("c", 2L);
        assertThat(current.droppedSince(previous)).isFalse();
    }

    @Test
    void givenACounterThatWentDown_whenCompared_thenItIsReportedAsDropped() {
        CumulativeCounters<String> previous = new CumulativeCounters<>(Map.of("a", 10L));

        assertThat(new CumulativeCounters<>(Map.of("a", 3L)).droppedSince(previous)).isTrue();
        assertThat(new CumulativeCounters<String>(Map.of()).droppedSince(previous)).isTrue();
    }

    @Test
    void givenTwoCpuReadings_whenBusyPercentIsTaken_thenItIsTheShareOfNonIdleTicks() {
        CpuTicks previous = new CpuTicks(1000, 800);
        CpuTicks current = new CpuTicks(1200, 950);

        assertThat(current.busyPercentSince(previous)).hasValue(25.0);
        assertThat(new CpuTicks(900, 700).busyPercentSince(previous)).isEmpty();
        assertThat(previous.busyPercentSince(previous)).isEmpty();
    }
}
