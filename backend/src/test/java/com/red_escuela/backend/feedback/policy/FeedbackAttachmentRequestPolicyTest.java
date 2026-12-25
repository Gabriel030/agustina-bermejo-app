package com.red_escuela.backend.feedback.policy;

import com.red_escuela.backend.feedback.domain.ReceiveFeedbackAttachmentCommand;
import com.red_escuela.backend.feedback.exception.FeedbackAttachmentRequestInvalidException;
import com.red_escuela.backend.feedback.exception.FeedbackAttachmentTypeUnsupportedException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeedbackAttachmentRequestPolicyTest {

    private static final String SHA = "a".repeat(64);

    private static ReceiveFeedbackAttachmentCommand command(int position, String contentType, String sha, byte[] content) {
        return new ReceiveFeedbackAttachmentCommand("ic_x", UUID.randomUUID(), position, contentType, sha, content);
    }

    @Test
    void acceptsPositionsOneToThree() {
        for (int position = 1; position <= 3; position++) {
            assertThat(FeedbackAttachmentRequestPolicy.requireValidShape(command(position, "image/png", SHA, new byte[]{1})).position()).isEqualTo(position);
        }
    }

    @Test
    void rejectsPositionZeroAndFour() {
        assertThatThrownBy(() -> FeedbackAttachmentRequestPolicy.requireValidShape(command(0, "image/png", SHA, new byte[]{1})))
                .isInstanceOf(FeedbackAttachmentRequestInvalidException.class);
        assertThatThrownBy(() -> FeedbackAttachmentRequestPolicy.requireValidShape(command(4, "image/png", SHA, new byte[]{1})))
                .isInstanceOf(FeedbackAttachmentRequestInvalidException.class);
    }

    @Test
    void rejectsMissingOrMalformedDigest() {
        assertThatThrownBy(() -> FeedbackAttachmentRequestPolicy.requireValidShape(command(1, "image/png", null, new byte[]{1})))
                .isInstanceOf(FeedbackAttachmentRequestInvalidException.class);
        assertThatThrownBy(() -> FeedbackAttachmentRequestPolicy.requireValidShape(command(1, "image/png", "zz", new byte[]{1})))
                .isInstanceOf(FeedbackAttachmentRequestInvalidException.class);
    }

    @Test
    void rejectsEmptyBody() {
        assertThatThrownBy(() -> FeedbackAttachmentRequestPolicy.requireValidShape(command(1, "image/png", SHA, new byte[0])))
                .isInstanceOf(FeedbackAttachmentRequestInvalidException.class);
    }

    @Test
    void rejectsContentTypesOtherThanJpegAndPng() {
        assertThatThrownBy(() -> FeedbackAttachmentRequestPolicy.requireValidShape(command(1, "image/svg+xml", SHA, new byte[]{1})))
                .isInstanceOf(FeedbackAttachmentTypeUnsupportedException.class);
        assertThatThrownBy(() -> FeedbackAttachmentRequestPolicy.requireValidShape(command(1, null, SHA, new byte[]{1})))
                .isInstanceOf(FeedbackAttachmentTypeUnsupportedException.class);
    }

    @Test
    void normalizesContentTypeParametersAndDigestCase() {
        ReceiveFeedbackAttachmentCommand valid = FeedbackAttachmentRequestPolicy.requireValidShape(command(1, "Image/JPEG; charset=binary", SHA.toUpperCase(), new byte[]{1}));

        assertThat(valid.contentType()).isEqualTo("image/jpeg");
        assertThat(valid.declaredSha256()).isEqualTo(SHA);
    }
}
