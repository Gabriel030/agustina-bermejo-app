package com.red_escuela.backend.identity.infrastructure;

import com.red_escuela.backend.shared.ratelimit.KeyedRateLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

@Component
public class PasskeyRateLimiter {
    private final KeyedRateLimiter limiter;

    public PasskeyRateLimiter(@Value("${auth.rate-limit.passkey.capacity:10}") int capacity,
                              @Value("${auth.rate-limit.passkey.refill-per-minute:10}") int refillPerMinute,
                              @Value("${auth.rate-limit.passkey.max-tracked-keys:10000}") int maxTrackedKeys) {
        this.limiter = new KeyedRateLimiter(capacity, refillPerMinute, maxTrackedKeys, Duration.ofMinutes(30), Clock.systemUTC());
    }

    public boolean tryConsume(String key) {
        if (!limiter.canTrack(key)) {
            return true;
        }
        return limiter.tryConsume(key).allowed();
    }

    @Scheduled(cron = "0 */10 * * * *", zone = "${app.timezone}")
    public void evictIdle() {
        limiter.evictIdle();
    }
}
