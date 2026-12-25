package com.red_escuela.backend.platform.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxBackoffTest {

    @Test
    void firstFailureWaitsOneMinute() {
        assertThat(OutboxBackoff.delayAfterFailedAttempts(1)).isEqualTo(Duration.ofMinutes(1));
    }

    @Test
    void eachFailureDoublesTheWait() {
        assertThat(OutboxBackoff.delayAfterFailedAttempts(2)).isEqualTo(Duration.ofMinutes(2));
        assertThat(OutboxBackoff.delayAfterFailedAttempts(3)).isEqualTo(Duration.ofMinutes(4));
        assertThat(OutboxBackoff.delayAfterFailedAttempts(9)).isEqualTo(Duration.ofMinutes(256));
    }

    @Test
    void waitIsCappedAtSixHours() {
        assertThat(OutboxBackoff.delayAfterFailedAttempts(10)).isEqualTo(Duration.ofHours(6));
        assertThat(OutboxBackoff.delayAfterFailedAttempts(500)).isEqualTo(Duration.ofHours(6));
    }

    @Test
    void zeroOrNegativeAttemptsWaitTheFirstDelay() {
        assertThat(OutboxBackoff.delayAfterFailedAttempts(0)).isEqualTo(Duration.ofMinutes(1));
        assertThat(OutboxBackoff.delayAfterFailedAttempts(-3)).isEqualTo(Duration.ofMinutes(1));
    }
}
