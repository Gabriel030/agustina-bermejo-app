package com.red_escuela.backend.chat;

import com.red_escuela.backend.chat.exception.ChatReviewReasonInvalidException;
import com.red_escuela.backend.chat.policy.ChatReviewPolicy;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChatReviewPolicyTest {

    @Test
    void aReasonOfExactlyTenCharactersAfterStrippingIsAccepted() {
        assertThat(ChatReviewPolicy.requireValidReason("  1234567890  ")).isEqualTo("1234567890");
    }

    @Test
    void aReasonOfNineCharactersIsRejected() {
        assertThatThrownBy(() -> ChatReviewPolicy.requireValidReason("123456789")).isInstanceOf(ChatReviewReasonInvalidException.class);
    }

    @Test
    void spacesDoNotCountTowardsTheMinimum() {
        assertThatThrownBy(() -> ChatReviewPolicy.requireValidReason("1234567     ")).isInstanceOf(ChatReviewReasonInvalidException.class);
    }

    @Test
    void aReasonOfFiveHundredCharactersIsAcceptedAndFiveHundredAndOneIsRejected() {
        assertThat(ChatReviewPolicy.requireValidReason("a".repeat(500))).hasSize(500);
        assertThatThrownBy(() -> ChatReviewPolicy.requireValidReason("a".repeat(501))).isInstanceOf(ChatReviewReasonInvalidException.class);
    }

    @Test
    void aMissingReasonIsRejected() {
        assertThatThrownBy(() -> ChatReviewPolicy.requireValidReason(null)).isInstanceOf(ChatReviewReasonInvalidException.class);
    }
}
