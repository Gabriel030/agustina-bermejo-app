package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.FeedbackFailureCode;
import com.red_escuela.backend.feedback.domain.FeedbackStatus;
import com.red_escuela.backend.feedback.entity.FeedbackSubmission;
import com.red_escuela.backend.feedback.repository.FeedbackAttachmentRepository;
import com.red_escuela.backend.feedback.repository.FeedbackSubmissionRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class FeedbackDeliveryRecorder {

    private final FeedbackSubmissionRepository feedbackSubmissionRepository;
    private final FeedbackAttachmentRepository feedbackAttachmentRepository;

    public FeedbackDeliveryRecorder(FeedbackSubmissionRepository feedbackSubmissionRepository, FeedbackAttachmentRepository feedbackAttachmentRepository) {
        this.feedbackSubmissionRepository = feedbackSubmissionRepository;
        this.feedbackAttachmentRepository = feedbackAttachmentRepository;
    }

    @Transactional
    public void markImageUploaded(UUID attachmentId, Instant now) {
        feedbackAttachmentRepository.findById(attachmentId).ifPresent(attachment -> attachment.setUploadedAt(now));
    }

    @Transactional
    public void markSent(UUID submissionId, Instant now) {
        feedbackSubmissionRepository.findById(submissionId).ifPresent(submission -> {
            submission.setStatus(FeedbackStatus.SENT);
            submission.setSentAt(now);
            submission.setLastErrorCode(null);
        });
    }

    @Transactional
    public void markRejected(UUID submissionId, FeedbackFailureCode code) {
        feedbackSubmissionRepository.findById(submissionId).ifPresent(submission -> {
            submission.setStatus(FeedbackStatus.REJECTED);
            submission.setLastErrorCode(code.name());
        });
    }

    @Transactional
    public void scheduleRetry(UUID submissionId, FeedbackFailureCode code, Instant now, Duration wait) {
        feedbackSubmissionRepository.findById(submissionId).ifPresent(submission -> {
            submission.setAttempts(submission.getAttempts() + 1);
            submission.setNextAttemptAt(now.plus(wait));
            submission.setLastErrorCode(code.name());
        });
    }

    @Transactional
    public int expireSubmissionsCreatedBefore(Instant cutoff) {
        List<FeedbackSubmission> stale = feedbackSubmissionRepository.findByStatusAndCreatedAtBefore(FeedbackStatus.PENDING, cutoff);
        stale.forEach(submission -> {
            submission.setStatus(FeedbackStatus.EXPIRED);
            submission.setLastErrorCode(FeedbackFailureCode.EXPIRED.name());
        });
        return stale.size();
    }
}
