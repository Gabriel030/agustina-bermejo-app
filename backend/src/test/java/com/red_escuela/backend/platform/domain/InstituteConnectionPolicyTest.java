package com.red_escuela.backend.platform.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class InstituteConnectionPolicyTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 11, 12, 0);

    private final InstituteConnectionPolicy policy = new InstituteConnectionPolicy(Duration.ofMinutes(15));

    @Test
    void neverSeenInstituteIsNeverConnected() {
        assertThat(policy.stateOf(null, NOW)).isEqualTo(InstituteConnectionState.NEVER_CONNECTED);
    }

    @Test
    void recentContactIsConnected() {
        assertThat(policy.stateOf(NOW.minusMinutes(5), NOW)).isEqualTo(InstituteConnectionState.CONNECTED);
    }

    @Test
    void contactExactlyAtTheLimitIsStillConnected() {
        assertThat(policy.stateOf(NOW.minusMinutes(15), NOW)).isEqualTo(InstituteConnectionState.CONNECTED);
    }

    @Test
    void contactOlderThanTheLimitIsOffline() {
        assertThat(policy.stateOf(NOW.minusMinutes(15).minusSeconds(1), NOW)).isEqualTo(InstituteConnectionState.OFFLINE);
    }
}
