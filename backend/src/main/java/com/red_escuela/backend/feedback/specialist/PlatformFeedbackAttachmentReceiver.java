package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.ExpectedFeedbackAttachment;
import com.red_escuela.backend.feedback.domain.FeedbackAttachmentReceipt;
import com.red_escuela.backend.feedback.domain.ReceiveFeedbackAttachmentCommand;
import com.red_escuela.backend.feedback.entity.PlatformFeedback;
import com.red_escuela.backend.feedback.entity.PlatformFeedbackAttachment;
import com.red_escuela.backend.feedback.exception.FeedbackAttachmentMismatchException;
import com.red_escuela.backend.feedback.exception.FeedbackAttachmentTypeUnsupportedException;
import com.red_escuela.backend.feedback.exception.PlatformFeedbackNotFoundException;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackAttachmentRepository;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackRepository;
import com.red_escuela.backend.shared.storage.FileStorageService;
import com.red_escuela.backend.shared.storage.StoredFeedbackImage;
import com.red_escuela.backend.shared.storage.TransactionBoundFileCleanup;
import com.red_escuela.backend.shared.storage.UnsupportedFileTypeException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackAttachmentReceiver {

    private static final TypeReference<List<ExpectedFeedbackAttachment>> EXPECTED_ATTACHMENTS = new TypeReference<>() {
    };

    private final PlatformFeedbackRepository platformFeedbackRepository;
    private final PlatformFeedbackAttachmentRepository platformFeedbackAttachmentRepository;
    private final FileStorageService fileStorageService;
    private final TransactionBoundFileCleanup transactionBoundFileCleanup;
    private final ObjectMapper objectMapper;

    public PlatformFeedbackAttachmentReceiver(PlatformFeedbackRepository platformFeedbackRepository,
                                              PlatformFeedbackAttachmentRepository platformFeedbackAttachmentRepository,
                                              FileStorageService fileStorageService, TransactionBoundFileCleanup transactionBoundFileCleanup,
                                              ObjectMapper objectMapper) {
        this.platformFeedbackRepository = platformFeedbackRepository;
        this.platformFeedbackAttachmentRepository = platformFeedbackAttachmentRepository;
        this.fileStorageService = fileStorageService;
        this.transactionBoundFileCleanup = transactionBoundFileCleanup;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public FeedbackAttachmentReceipt receiveOnce(Long instituteId, ReceiveFeedbackAttachmentCommand command) {
        PlatformFeedback feedback = platformFeedbackRepository.findByInstituteIdAndExternalId(instituteId, command.messageId())
                .orElseThrow(PlatformFeedbackNotFoundException::new);
        ExpectedFeedbackAttachment expected = expectedAttachmentOf(feedback, command.position());
        requireDeclaredMatches(expected, command);
        Optional<PlatformFeedbackAttachment> alreadyStored = platformFeedbackAttachmentRepository.findByFeedbackIdAndPosition(feedback.getId(), (short) command.position());
        if (alreadyStored.isPresent()) {
            return new FeedbackAttachmentReceipt(command.messageId(), command.position(), true);
        }
        StoredFeedbackImage storedImage = storeOnDisk(feedback, command);
        transactionBoundFileCleanup.deleteIfRolledBack(storedImage.relativePath());
        requireStoredMatches(expected, storedImage);
        platformFeedbackAttachmentRepository.save(attachmentOf(feedback, command.position(), storedImage));
        return new FeedbackAttachmentReceipt(command.messageId(), command.position(), false);
    }

    private ExpectedFeedbackAttachment expectedAttachmentOf(PlatformFeedback feedback, int position) {
        List<ExpectedFeedbackAttachment> expectedAttachments = objectMapper.readValue(feedback.getExpectedAttachments(), EXPECTED_ATTACHMENTS);
        return expectedAttachments.stream()
                .filter(expected -> expected.position() == position)
                .findFirst()
                .orElseThrow(FeedbackAttachmentMismatchException::new);
    }

    private void requireDeclaredMatches(ExpectedFeedbackAttachment expected, ReceiveFeedbackAttachmentCommand command) {
        boolean sameDigest = expected.sha256().equals(command.declaredSha256());
        boolean sameSize = expected.sizeBytes() == command.content().length;
        if (!sameDigest || !sameSize) {
            throw new FeedbackAttachmentMismatchException();
        }
    }

    private StoredFeedbackImage storeOnDisk(PlatformFeedback feedback, ReceiveFeedbackAttachmentCommand command) {
        try {
            return fileStorageService.storeFeedbackImage(feedback.getId(), command.content(), command.contentType());
        } catch (UnsupportedFileTypeException unsupported) {
            throw new FeedbackAttachmentTypeUnsupportedException();
        }
    }

    private void requireStoredMatches(ExpectedFeedbackAttachment expected, StoredFeedbackImage storedImage) {
        boolean sameDigest = expected.sha256().equals(storedImage.sha256());
        boolean sameType = expected.contentType().equals(storedImage.contentType());
        if (!sameDigest || !sameType) {
            throw new FeedbackAttachmentMismatchException();
        }
    }

    private PlatformFeedbackAttachment attachmentOf(PlatformFeedback feedback, int position, StoredFeedbackImage storedImage) {
        return PlatformFeedbackAttachment.builder()
                .feedbackId(feedback.getId())
                .position((short) position)
                .storagePath(storedImage.relativePath())
                .contentType(storedImage.contentType())
                .sizeBytes(storedImage.sizeBytes())
                .sha256(storedImage.sha256())
                .build();
    }
}
