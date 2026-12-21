package com.red_escuela.backend.identity.infrastructure;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PasskeyRateLimiterTest {

    @Test
    void rateLimitRejectsAfterCapacityPerKeyAndKeepsOtherKeysIndependent() {
        PasskeyRateLimiter limiter = new PasskeyRateLimiter(2, 1, 100);

        assertThat(limiter.tryConsume("10.0.0.1")).isTrue();
        assertThat(limiter.tryConsume("10.0.0.1")).isTrue();
        assertThat(limiter.tryConsume("10.0.0.1")).isFalse();
        assertThat(limiter.tryConsume("10.0.0.2")).isTrue();
    }
}
