package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.FeedbackAttachmentUploadOutcome;
import com.red_escuela.backend.feedback.domain.FeedbackDelivery;
import com.red_escuela.backend.feedback.domain.FeedbackFailureCode;
import com.red_escuela.backend.feedback.domain.FeedbackPendingImage;
import com.red_escuela.backend.feedback.policy.FeedbackUploadBackoff;
import com.red_escuela.backend.platform.model.OutboxStatus;
import com.red_escuela.backend.shared.scheduling.ScheduledJobFailureCounter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class FeedbackAttachmentUploadJob {

    static final Duration EXPIRATION = Duration.ofDays(14);

    private static final Logger log = LoggerFactory.getLogger(FeedbackAttachmentUploadJob.class);
    private static final String JOB_NAME = "FeedbackAttachmentUploadJob";

    private final FeedbackDeliveryFinder feedbackDeliveryFinder;
    private final FeedbackMessageStatusReader feedbackMessageStatusReader;
    private final FeedbackAttachmentUploader feedbackAttachmentUploader;
    private final FeedbackDeliveryRecorder feedbackDeliveryRecorder;
    private final FeedbackDeliveryMetrics feedbackDeliveryMetrics;
    private final ScheduledJobFailureCounter failureCounter;
    private final Clock clock;

    public FeedbackAttachmentUploadJob(FeedbackDeliveryFinder feedbackDeliveryFinder, FeedbackMessageStatusReader feedbackMessageStatusReader,
                                       FeedbackAttachmentUploader feedbackAttachmentUploader, FeedbackDeliveryRecorder feedbackDeliveryRecorder,
                                       FeedbackDeliveryMetrics feedbackDeliveryMetrics, ScheduledJobFailureCounter failureCounter, Clock clock) {
        this.feedbackDeliveryFinder = feedbackDeliveryFinder;
        this.feedbackMessageStatusReader = feedbackMessageStatusReader;
        this.feedbackAttachmentUploader = feedbackAttachmentUploader;
        this.feedbackDeliveryRecorder = feedbackDeliveryRecorder;
        this.feedbackDeliveryMetrics = feedbackDeliveryMetrics;
        this.failureCounter = failureCounter;
        this.clock = clock;
    }

    public void uploadDueAttachments() {
        Instant now = clock.instant();
        int expired = feedbackDeliveryRecorder.expireSubmissionsCreatedBefore(now.minus(EXPIRATION));
        feedbackDeliveryMetrics.countExpiredSubmissions(expired);
        for (UUID submissionId : feedbackDeliveryFinder.findDueSubmissionIds(now)) {
            advanceSafely(submissionId, now);
        }
    }

    public void advanceSubmission(UUID submissionId, Instant now) {
        Optional<FeedbackDelivery> found = feedbackDeliveryFinder.findDelivery(submissionId);
        if (found.isEmpty()) {
            return;
        }
        FeedbackDelivery delivery = found.get();
        OutboxStatus messageStatus = feedbackMessageStatusReader.statusOf(delivery.messageId()).orElse(OutboxStatus.REJECTED);
        switch (messageStatus) {
            case PENDING -> log.debug("El mensaje de feedback {} todavía no salió", delivery.messageId());
            case REJECTED -> reject(delivery, FeedbackFailureCode.MESSAGE_REJECTED);
            case SENT -> uploadPendingImagesOf(delivery, now);
        }
    }

    private void advanceSafely(UUID submissionId, Instant now) {
        try {
            advanceSubmission(submissionId, now);
        } catch (RuntimeException failure) {
            log.warn("No se pudo avanzar el envío de feedback {}: {}", submissionId, failure.getMessage());
            failureCounter.record(JOB_NAME, failure);
        }
    }

    private void uploadPendingImagesOf(FeedbackDelivery delivery, Instant now) {
        for (FeedbackPendingImage image : delivery.pendingImages()) {
            FeedbackAttachmentUploadOutcome outcome = feedbackAttachmentUploader.upload(delivery.messageId(), image);
            boolean continueWithNextImage = applyOutcome(outcome, delivery, image, now);
            if (!continueWithNextImage) {
                return;
            }
        }
        feedbackDeliveryRecorder.markSent(delivery.submissionId(), now);
    }

    private boolean applyOutcome(FeedbackAttachmentUploadOutcome outcome, FeedbackDelivery delivery, FeedbackPendingImage image, Instant now) {
        switch (outcome.kind()) {
            case UPLOADED -> {
                feedbackDeliveryRecorder.markImageUploaded(image.attachmentId(), now);
                return true;
            }
            case RETRY_LATER -> {
                Duration wait = FeedbackUploadBackoff.waitAfterFailureNumber(delivery.attempts() + 1, outcome.retryAfter());
                feedbackDeliveryRecorder.scheduleRetry(delivery.submissionId(), FeedbackFailureCode.UPLOAD_FAILED, now, wait);
                return false;
            }
            case CREDENTIAL_REJECTED -> {
                log.warn("La central rechazó la credencial al subir la imagen {} del feedback {}", image.position(), delivery.messageId());
                feedbackDeliveryRecorder.scheduleRetry(delivery.submissionId(), FeedbackFailureCode.CREDENTIAL_REJECTED, now, FeedbackUploadBackoff.CREDENTIAL_REJECTED_WAIT);
                return false;
            }
            case REJECTED -> {
                reject(delivery, FeedbackFailureCode.ATTACHMENT_REJECTED);
                return false;
            }
        }
        return false;
    }

    private void reject(FeedbackDelivery delivery, FeedbackFailureCode failureCode) {
        log.warn("Feedback {} rechazado: {}", delivery.messageId(), failureCode);
        feedbackDeliveryRecorder.markRejected(delivery.submissionId(), failureCode);
        feedbackDeliveryMetrics.countRejectedSubmission(failureCode);
    }
}
