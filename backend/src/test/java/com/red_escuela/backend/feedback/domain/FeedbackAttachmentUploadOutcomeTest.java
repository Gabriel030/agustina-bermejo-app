package com.red_escuela.backend.feedback.domain;

import com.red_escuela.backend.feedback.domain.FeedbackAttachmentUploadOutcome.Kind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class FeedbackAttachmentUploadOutcomeTest {

    @ParameterizedTest
    @ValueSource(ints = {200, 201})
    void createdAndAlreadyStoredCountAsUploaded(int status) {
        assertThat(FeedbackAttachmentUploadOutcome.ofHttpStatus(status, Duration.ZERO).kind()).isEqualTo(Kind.UPLOADED);
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 403})
    void unauthorizedAndForbiddenMeanTheCredentialWasRejected(int status) {
        assertThat(FeedbackAttachmentUploadOutcome.ofHttpStatus(status, Duration.ZERO).kind()).isEqualTo(Kind.CREDENTIAL_REJECTED);
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 413, 415, 422})
    void definitiveRefusalsAreRejected(int status) {
        assertThat(FeedbackAttachmentUploadOutcome.ofHttpStatus(status, Duration.ZERO).kind()).isEqualTo(Kind.REJECTED);
    }

    @ParameterizedTest
    @ValueSource(ints = {404, 408, 429, 500, 502, 503})
    void notFoundTooManyRequestsAndServerErrorsAreRetriedLater(int status) {
        assertThat(FeedbackAttachmentUploadOutcome.ofHttpStatus(status, Duration.ZERO).kind()).isEqualTo(Kind.RETRY_LATER);
    }

    @Test
    void retryLaterKeepsTheRetryAfterTheCentralSent() {
        FeedbackAttachmentUploadOutcome outcome = FeedbackAttachmentUploadOutcome.ofHttpStatus(429, Duration.ofSeconds(90));

        assertThat(outcome.retryAfter()).isEqualTo(Duration.ofSeconds(90));
    }
}
