package com.red_escuela.backend.platform.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class PanelSyncScheduleTest {

    private static final Instant NOW = Instant.parse("2026-12-11T12:00:00Z");

    private final PanelSyncSchedule schedule = new PanelSyncSchedule(Duration.ofMinutes(5));

    @Test
    void firstAttemptIsDueImmediately() {
        assertThat(schedule.isDue(NOW)).isTrue();
    }

    @Test
    void afterASuccessTheNextAttemptWaitsForTheRequestedInterval() {
        schedule.recordSuccess(NOW, Duration.ofMinutes(5));

        assertThat(schedule.isDue(NOW.plusSeconds(299))).isFalse();
        assertThat(schedule.isDue(NOW.plusSeconds(300))).isTrue();
    }

    @Test
    void requestedIntervalIsClampedBetweenOneMinuteAndOneHour() {
        schedule.recordSuccess(NOW, Duration.ZERO);
        assertThat(schedule.isDue(NOW.plusSeconds(59))).isFalse();
        assertThat(schedule.isDue(NOW.plusSeconds(60))).isTrue();

        schedule.recordSuccess(NOW, Duration.ofDays(30));
        assertThat(schedule.isDue(NOW.plus(Duration.ofMinutes(59)))).isFalse();
        assertThat(schedule.isDue(NOW.plus(Duration.ofHours(1)))).isTrue();
    }

    @Test
    void failuresBackOffExponentiallyUpToTheMaximum() {
        schedule.recordFailure(NOW);
        assertThat(schedule.isDue(NOW.plusSeconds(29))).isFalse();
        assertThat(schedule.isDue(NOW.plusSeconds(30))).isTrue();

        schedule.recordFailure(NOW);
        assertThat(schedule.isDue(NOW.plusSeconds(59))).isFalse();
        assertThat(schedule.isDue(NOW.plusSeconds(60))).isTrue();

        for (int i = 0; i < 10; i++) {
            schedule.recordFailure(NOW);
        }
        assertThat(schedule.isDue(NOW.plusSeconds(299))).isFalse();
        assertThat(schedule.isDue(NOW.plusSeconds(300))).isTrue();
        assertThat(schedule.consecutiveFailures()).isEqualTo(12);
    }

    @Test
    void aSuccessResetsTheFailureCount() {
        schedule.recordFailure(NOW);
        schedule.recordFailure(NOW);

        schedule.recordSuccess(NOW, Duration.ofMinutes(5));

        assertThat(schedule.consecutiveFailures()).isZero();
    }
}
