package com.red_escuela.backend.attendance.policy;

import com.red_escuela.backend.attendance.exception.ClassSessionObservationsTooLongException;
import com.red_escuela.backend.attendance.exception.ClassSessionTopicTooLongException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClassSessionNotesPolicyTest {

    private final ClassSessionNotesPolicy policy = new ClassSessionNotesPolicy();

    @Test
    void acceptsNullNotes() {
        assertThatCode(() -> policy.requireWithinLimits(null, null)).doesNotThrowAnyException();
    }

    @Test
    void acceptsTopicAndObservationsAtTheExactLimit() {
        assertThatCode(() -> policy.requireWithinLimits("t".repeat(1000), "o".repeat(500))).doesNotThrowAnyException();
    }

    @Test
    void rejectsTopicOneCharacterOverTheLimit() {
        assertThatThrownBy(() -> policy.requireWithinLimits("t".repeat(1001), null))
                .isInstanceOf(ClassSessionTopicTooLongException.class);
    }

    @Test
    void rejectsObservationsOneCharacterOverTheLimit() {
        assertThatThrownBy(() -> policy.requireWithinLimits(null, "o".repeat(501)))
                .isInstanceOf(ClassSessionObservationsTooLongException.class);
    }

    @Test
    void reportsTheTopicFirstWhenBothAreOverTheLimit() {
        assertThatThrownBy(() -> policy.requireWithinLimits("t".repeat(1001), "o".repeat(501)))
                .isInstanceOf(ClassSessionTopicTooLongException.class);
    }
}
