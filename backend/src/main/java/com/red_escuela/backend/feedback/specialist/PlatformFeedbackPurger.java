package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.entity.PlatformFeedback;
import com.red_escuela.backend.feedback.entity.PlatformFeedbackAttachment;
import com.red_escuela.backend.feedback.entity.PlatformFeedbackNote;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackAttachmentRepository;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackNoteRepository;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackRepository;
import com.red_escuela.backend.shared.storage.TransactionBoundFileCleanup;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackPurger {

    private final PlatformFeedbackRepository platformFeedbackRepository;
    private final PlatformFeedbackAttachmentRepository platformFeedbackAttachmentRepository;
    private final PlatformFeedbackNoteRepository platformFeedbackNoteRepository;
    private final TransactionBoundFileCleanup transactionBoundFileCleanup;

    public PlatformFeedbackPurger(PlatformFeedbackRepository platformFeedbackRepository, PlatformFeedbackAttachmentRepository platformFeedbackAttachmentRepository,
                                  PlatformFeedbackNoteRepository platformFeedbackNoteRepository, TransactionBoundFileCleanup transactionBoundFileCleanup) {
        this.platformFeedbackRepository = platformFeedbackRepository;
        this.platformFeedbackAttachmentRepository = platformFeedbackAttachmentRepository;
        this.platformFeedbackNoteRepository = platformFeedbackNoteRepository;
        this.transactionBoundFileCleanup = transactionBoundFileCleanup;
    }

    @Transactional
    public boolean purgeFeedback(UUID feedbackId) {
        Optional<PlatformFeedback> found = platformFeedbackRepository.findById(feedbackId);
        if (found.isEmpty()) {
            return false;
        }
        List<PlatformFeedbackAttachment> attachments = platformFeedbackAttachmentRepository.findByFeedbackIdOrderByPosition(feedbackId);
        List<PlatformFeedbackNote> notes = platformFeedbackNoteRepository.findByFeedbackIdOrderByCreatedAtAsc(feedbackId);
        attachments.forEach(attachment -> transactionBoundFileCleanup.deleteAfterCommit(attachment.getStoragePath()));
        platformFeedbackNoteRepository.deleteAll(notes);
        platformFeedbackAttachmentRepository.deleteAll(attachments);
        platformFeedbackRepository.delete(found.get());
        return true;
    }
}
