package com.red_escuela.backend.feedback.policy;

import com.red_escuela.backend.feedback.exception.PlatformFeedbackRequestInvalidException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlatformFeedbackNotePolicyTest {

    @Test
    void bodyOfExactlyOneThousandCharactersIsAccepted() {
        assertThat(PlatformFeedbackNotePolicy.requireValidBody("a".repeat(1000))).hasSize(1000);
    }

    @Test
    void bodyOfOneThousandAndOneCharactersIsRejected() {
        assertThatThrownBy(() -> PlatformFeedbackNotePolicy.requireValidBody("a".repeat(1001))).isInstanceOf(PlatformFeedbackRequestInvalidException.class);
    }

    @Test
    void blankOrMissingBodyIsRejected() {
        assertThatThrownBy(() -> PlatformFeedbackNotePolicy.requireValidBody("   ")).isInstanceOf(PlatformFeedbackRequestInvalidException.class);
        assertThatThrownBy(() -> PlatformFeedbackNotePolicy.requireValidBody(null)).isInstanceOf(PlatformFeedbackRequestInvalidException.class);
    }

    @Test
    void bodyIsStripped() {
        assertThat(PlatformFeedbackNotePolicy.requireValidBody("  Llamar a Ana  ")).isEqualTo("Llamar a Ana");
    }
}
