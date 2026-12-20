package com.red_escuela.backend.shared.mail;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

@Component
public class MailHourlyBudget {

    private static final Duration WINDOW = Duration.ofHours(1);

    private final int hourlyLimit;
    private final int reservedForIdentity;
    private final Clock clock;
    private final Deque<Instant> sentAt = new ArrayDeque<>();

    @Autowired
    public MailHourlyBudget(@Value("${app.mail.hourly-limit:0}") int hourlyLimit,
                            @Value("${app.mail.hourly-reserved-for-identity:0}") int reservedForIdentity,
                            Clock clock) {
        if (hourlyLimit < 0) {
            throw new IllegalArgumentException("app.mail.hourly-limit cannot be negative");
        }
        if (reservedForIdentity < 0 || (hourlyLimit > 0 && reservedForIdentity >= hourlyLimit)) {
            throw new IllegalArgumentException("app.mail.hourly-reserved-for-identity must be between 0 and app.mail.hourly-limit minus one");
        }
        this.hourlyLimit = hourlyLimit;
        this.reservedForIdentity = reservedForIdentity;
        this.clock = clock;
    }

    public boolean isEnabled() {
        return hourlyLimit > 0;
    }

    public synchronized void recordSent() {
        if (!isEnabled()) {
            return;
        }
        Instant now = clock.instant();
        evictOlderThanWindow(now);
        sentAt.addLast(now);
    }

    public synchronized int sentInLastHour() {
        evictOlderThanWindow(clock.instant());
        return sentAt.size();
    }

    public synchronized void assertRoomForBulk() {
        if (!isEnabled()) {
            return;
        }
        Instant now = clock.instant();
        evictOlderThanWindow(now);
        int bulkCeiling = hourlyLimit - reservedForIdentity;
        if (sentAt.size() >= bulkCeiling) {
            Instant oldest = sentAt.peekFirst();
            Duration retryAfter = oldest == null ? WINDOW : Duration.between(now, oldest.plus(WINDOW));
            throw new MailHourlyLimitExceededException(retryAfter.isNegative() || retryAfter.isZero() ? Duration.ofSeconds(1) : retryAfter);
        }
    }

    private void evictOlderThanWindow(Instant now) {
        Instant cutoff = now.minus(WINDOW);
        while (!sentAt.isEmpty() && !sentAt.peekFirst().isAfter(cutoff)) {
            sentAt.removeFirst();
        }
    }
}
