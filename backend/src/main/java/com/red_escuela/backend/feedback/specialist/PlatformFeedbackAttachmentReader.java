package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackAttachmentContent;
import com.red_escuela.backend.feedback.entity.PlatformFeedbackAttachment;
import com.red_escuela.backend.feedback.exception.PlatformFeedbackAttachmentNotFoundException;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackAttachmentRepository;
import com.red_escuela.backend.shared.storage.FileStorageService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackAttachmentReader {

    private final PlatformFeedbackAttachmentRepository platformFeedbackAttachmentRepository;
    private final FileStorageService fileStorageService;

    public PlatformFeedbackAttachmentReader(PlatformFeedbackAttachmentRepository platformFeedbackAttachmentRepository, FileStorageService fileStorageService) {
        this.platformFeedbackAttachmentRepository = platformFeedbackAttachmentRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public PlatformFeedbackAttachmentContent readAttachment(UUID feedbackId, short position) {
        PlatformFeedbackAttachment attachment = platformFeedbackAttachmentRepository.findByFeedbackIdAndPosition(feedbackId, position)
                .orElseThrow(PlatformFeedbackAttachmentNotFoundException::new);
        if (!fileStorageService.exists(attachment.getStoragePath())) {
            throw new PlatformFeedbackAttachmentNotFoundException();
        }
        return new PlatformFeedbackAttachmentContent(fileStorageService.readBytes(attachment.getStoragePath()), attachment.getContentType());
    }
}
