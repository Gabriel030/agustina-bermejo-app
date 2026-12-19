package com.red_escuela.backend.shared.mail;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MailHourlyBudgetTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-19T12:00:00Z"));

    @Test
    void aDisabledBudgetNeverBlocksNorCounts() {
        MailHourlyBudget budget = new MailHourlyBudget(0, 0, clock);

        for (int i = 0; i < 500; i++) {
            budget.recordSent();
        }

        assertThat(budget.isEnabled()).isFalse();
        assertThat(budget.sentInLastHour()).isZero();
        assertThatCode(budget::assertRoomForBulk).doesNotThrowAnyException();
    }

    @Test
    void bulkSendsStopAtTheLimitMinusTheIdentityReserve() {
        MailHourlyBudget budget = new MailHourlyBudget(100, 20, clock);

        for (int i = 0; i < 79; i++) {
            budget.assertRoomForBulk();
            budget.recordSent();
        }
        budget.assertRoomForBulk();
        budget.recordSent();

        assertThat(budget.sentInLastHour()).isEqualTo(80);
        assertThatThrownBy(budget::assertRoomForBulk).isInstanceOf(MailHourlyLimitExceededException.class);
    }

    @Test
    void identitySendsAreRecordedAboveTheBulkCeilingAndAreNeverBlocked() {
        MailHourlyBudget budget = new MailHourlyBudget(100, 20, clock);
        for (int i = 0; i < 80; i++) {
            budget.recordSent();
        }

        for (int i = 0; i < 20; i++) {
            budget.recordSent();
        }

        assertThat(budget.sentInLastHour()).isEqualTo(100);
        assertThatThrownBy(budget::assertRoomForBulk).isInstanceOf(MailHourlyLimitExceededException.class);
    }

    @Test
    void identityUsageEatsIntoTheBulkRoom() {
        MailHourlyBudget budget = new MailHourlyBudget(100, 20, clock);
        for (int i = 0; i < 95; i++) {
            budget.recordSent();
        }

        assertThatThrownBy(budget::assertRoomForBulk).isInstanceOf(MailHourlyLimitExceededException.class);
    }

    @Test
    void roomComesBackWhenTheOldestSendLeavesTheHourAndTheExceptionSaysWhen() {
        MailHourlyBudget budget = new MailHourlyBudget(10, 0, clock);
        for (int i = 0; i < 10; i++) {
            budget.recordSent();
            clock.advance(Duration.ofMinutes(1));
        }

        assertThatThrownBy(budget::assertRoomForBulk)
                .isInstanceOfSatisfying(MailHourlyLimitExceededException.class,
                        limit -> assertThat(limit.retryAfter()).isEqualTo(Duration.ofMinutes(50)));

        clock.advance(Duration.ofMinutes(50));

        assertThatCode(budget::assertRoomForBulk).doesNotThrowAnyException();
        assertThat(budget.sentInLastHour()).isEqualTo(9);
    }

    @Test
    void aSendExactlyOneHourOldNoLongerCounts() {
        MailHourlyBudget budget = new MailHourlyBudget(1, 0, clock);
        budget.recordSent();

        clock.advance(Duration.ofHours(1));

        assertThat(budget.sentInLastHour()).isZero();
        assertThatCode(budget::assertRoomForBulk).doesNotThrowAnyException();
    }

    @Test
    void invalidReserveIsRejectedAtStartup() {
        assertThatThrownBy(() -> new MailHourlyBudget(100, 100, clock)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MailHourlyBudget(-1, 0, clock)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MailHourlyBudget(100, -1, clock)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theLimitExceptionNeverCountsAsAProviderFailure() {
        assertThat(MailCircuit.countsAsProviderFailure(new MailHourlyLimitExceededException(Duration.ofMinutes(5)))).isFalse();
    }

    static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
