package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.entity.FeedbackAttachment;
import com.red_escuela.backend.feedback.entity.FeedbackSubmission;
import com.red_escuela.backend.feedback.repository.FeedbackAttachmentRepository;
import com.red_escuela.backend.feedback.repository.FeedbackSubmissionRepository;
import com.red_escuela.backend.shared.storage.TransactionBoundFileCleanup;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class FeedbackSubmissionPurger {

    private final FeedbackSubmissionRepository feedbackSubmissionRepository;
    private final FeedbackAttachmentRepository feedbackAttachmentRepository;
    private final TransactionBoundFileCleanup transactionBoundFileCleanup;

    public FeedbackSubmissionPurger(FeedbackSubmissionRepository feedbackSubmissionRepository, FeedbackAttachmentRepository feedbackAttachmentRepository,
                                    TransactionBoundFileCleanup transactionBoundFileCleanup) {
        this.feedbackSubmissionRepository = feedbackSubmissionRepository;
        this.feedbackAttachmentRepository = feedbackAttachmentRepository;
        this.transactionBoundFileCleanup = transactionBoundFileCleanup;
    }

    @Transactional
    public boolean purgeSubmission(UUID submissionId, Instant now) {
        Optional<FeedbackSubmission> found = feedbackSubmissionRepository.findById(submissionId);
        if (found.isEmpty() || found.get().isPurged()) {
            return false;
        }
        List<FeedbackAttachment> attachments = feedbackAttachmentRepository.findBySubmissionIdOrderByPosition(submissionId);
        attachments.forEach(attachment -> transactionBoundFileCleanup.deleteAfterCommit(attachment.getStoragePath()));
        feedbackAttachmentRepository.deleteAll(attachments);
        found.get().purgeContent(now);
        return true;
    }
}
