package com.red_escuela.backend.feedback.policy;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class FeedbackUploadBackoffTest {

    @Test
    void waitsOneFiveThirtyMinutesTwoAndSixHoursOnTheFirstFiveFailures() {
        assertThat(FeedbackUploadBackoff.waitAfterFailureNumber(1, Duration.ZERO)).isEqualTo(Duration.ofMinutes(1));
        assertThat(FeedbackUploadBackoff.waitAfterFailureNumber(2, Duration.ZERO)).isEqualTo(Duration.ofMinutes(5));
        assertThat(FeedbackUploadBackoff.waitAfterFailureNumber(3, Duration.ZERO)).isEqualTo(Duration.ofMinutes(30));
        assertThat(FeedbackUploadBackoff.waitAfterFailureNumber(4, Duration.ZERO)).isEqualTo(Duration.ofHours(2));
        assertThat(FeedbackUploadBackoff.waitAfterFailureNumber(5, Duration.ZERO)).isEqualTo(Duration.ofHours(6));
    }

    @Test
    void keepsWaitingSixHoursAfterTheFifthFailure() {
        assertThat(FeedbackUploadBackoff.waitAfterFailureNumber(6, Duration.ZERO)).isEqualTo(Duration.ofHours(6));
        assertThat(FeedbackUploadBackoff.waitAfterFailureNumber(40, Duration.ZERO)).isEqualTo(Duration.ofHours(6));
    }

    @Test
    void treatsAFailureNumberBelowOneAsTheFirstFailure() {
        assertThat(FeedbackUploadBackoff.waitAfterFailureNumber(0, Duration.ZERO)).isEqualTo(Duration.ofMinutes(1));
    }

    @Test
    void honorsRetryAfterWhenItIsLongerThanTheScheduledWait() {
        assertThat(FeedbackUploadBackoff.waitAfterFailureNumber(1, Duration.ofMinutes(10))).isEqualTo(Duration.ofMinutes(10));
    }

    @Test
    void ignoresRetryAfterWhenItIsShorterThanTheScheduledWait() {
        assertThat(FeedbackUploadBackoff.waitAfterFailureNumber(3, Duration.ofSeconds(30))).isEqualTo(Duration.ofMinutes(30));
    }

    @Test
    void retryAfterEqualToTheScheduledWaitChangesNothing() {
        assertThat(FeedbackUploadBackoff.waitAfterFailureNumber(2, Duration.ofMinutes(5))).isEqualTo(Duration.ofMinutes(5));
    }
}
