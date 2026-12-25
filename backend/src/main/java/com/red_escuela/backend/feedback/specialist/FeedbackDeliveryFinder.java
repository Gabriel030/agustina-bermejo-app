package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.FeedbackDelivery;
import com.red_escuela.backend.feedback.domain.FeedbackPendingImage;
import com.red_escuela.backend.feedback.domain.FeedbackStatus;
import com.red_escuela.backend.feedback.entity.FeedbackAttachment;
import com.red_escuela.backend.feedback.entity.FeedbackSubmission;
import com.red_escuela.backend.feedback.repository.FeedbackAttachmentRepository;
import com.red_escuela.backend.feedback.repository.FeedbackSubmissionRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class FeedbackDeliveryFinder {

    private static final int BATCH_SIZE = 50;

    private final FeedbackSubmissionRepository feedbackSubmissionRepository;
    private final FeedbackAttachmentRepository feedbackAttachmentRepository;

    public FeedbackDeliveryFinder(FeedbackSubmissionRepository feedbackSubmissionRepository, FeedbackAttachmentRepository feedbackAttachmentRepository) {
        this.feedbackSubmissionRepository = feedbackSubmissionRepository;
        this.feedbackAttachmentRepository = feedbackAttachmentRepository;
    }

    @Transactional(readOnly = true)
    public List<UUID> findDueSubmissionIds(Instant now) {
        return feedbackSubmissionRepository.findDueIdsByStatus(FeedbackStatus.PENDING, now, PageRequest.of(0, BATCH_SIZE));
    }

    @Transactional(readOnly = true)
    public Optional<FeedbackDelivery> findDelivery(UUID submissionId) {
        return feedbackSubmissionRepository.findById(submissionId)
                .filter(submission -> submission.getStatus() == FeedbackStatus.PENDING)
                .filter(submission -> submission.getOutboxMessageId() != null)
                .map(this::deliveryOf);
    }

    private FeedbackDelivery deliveryOf(FeedbackSubmission submission) {
        List<FeedbackPendingImage> pendingImages = feedbackAttachmentRepository.findBySubmissionIdAndUploadedAtIsNullOrderByPosition(submission.getId()).stream()
                .map(FeedbackDeliveryFinder::pendingImageOf)
                .toList();
        return new FeedbackDelivery(submission.getId(), submission.getOutboxMessageId(), submission.getAttempts(), pendingImages);
    }

    private static FeedbackPendingImage pendingImageOf(FeedbackAttachment attachment) {
        return new FeedbackPendingImage(attachment.getId(), attachment.getPosition(), attachment.getStoragePath(), attachment.getContentType(), attachment.getSha256());
    }
}
