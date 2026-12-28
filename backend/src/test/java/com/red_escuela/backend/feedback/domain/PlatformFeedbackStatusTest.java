package com.red_escuela.backend.feedback.domain;

import org.junit.jupiter.api.Test;

import static com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus.NEW;
import static com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus.RESOLVED;
import static com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus.SEEN;
import static org.assertj.core.api.Assertions.assertThat;

class PlatformFeedbackStatusTest {

    @Test
    void validMovesAreTheFourOfTheInbox() {
        assertThat(NEW.canMoveTo(SEEN)).isTrue();
        assertThat(SEEN.canMoveTo(NEW)).isTrue();
        assertThat(SEEN.canMoveTo(RESOLVED)).isTrue();
        assertThat(RESOLVED.canMoveTo(SEEN)).isTrue();
    }

    @Test
    void everyOtherMoveIsRejected() {
        assertThat(NEW.canMoveTo(NEW)).isFalse();
        assertThat(NEW.canMoveTo(RESOLVED)).isFalse();
        assertThat(SEEN.canMoveTo(SEEN)).isFalse();
        assertThat(RESOLVED.canMoveTo(NEW)).isFalse();
        assertThat(RESOLVED.canMoveTo(RESOLVED)).isFalse();
    }
}
