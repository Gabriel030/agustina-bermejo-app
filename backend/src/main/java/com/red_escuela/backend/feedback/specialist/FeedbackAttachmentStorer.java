package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.entity.FeedbackAttachment;
import com.red_escuela.backend.feedback.exception.FeedbackAttachmentTypeUnsupportedException;
import com.red_escuela.backend.feedback.repository.FeedbackAttachmentRepository;
import com.red_escuela.backend.shared.storage.FileStorageService;
import com.red_escuela.backend.shared.storage.StoredFeedbackImage;
import com.red_escuela.backend.shared.storage.TransactionBoundFileCleanup;
import com.red_escuela.backend.shared.storage.UnsupportedFileTypeException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

@Component
public class FeedbackAttachmentStorer {

    private final FileStorageService fileStorageService;
    private final TransactionBoundFileCleanup transactionBoundFileCleanup;
    private final FeedbackAttachmentRepository feedbackAttachmentRepository;

    public FeedbackAttachmentStorer(FileStorageService fileStorageService, TransactionBoundFileCleanup transactionBoundFileCleanup,
                                    FeedbackAttachmentRepository feedbackAttachmentRepository) {
        this.fileStorageService = fileStorageService;
        this.transactionBoundFileCleanup = transactionBoundFileCleanup;
        this.feedbackAttachmentRepository = feedbackAttachmentRepository;
    }

    public List<FeedbackAttachment> storeImagesOf(UUID submissionId, List<MultipartFile> images) {
        return IntStream.range(0, images.size()).mapToObj(index -> storeImage(submissionId, (short) (index + 1), images.get(index))).toList();
    }

    private FeedbackAttachment storeImage(UUID submissionId, short position, MultipartFile image) {
        StoredFeedbackImage storedImage = storeOnDisk(submissionId, image);
        transactionBoundFileCleanup.deleteIfRolledBack(storedImage.relativePath());
        FeedbackAttachment attachment = FeedbackAttachment.builder()
                .submissionId(submissionId)
                .position(position)
                .storagePath(storedImage.relativePath())
                .contentType(storedImage.contentType())
                .sizeBytes(storedImage.sizeBytes())
                .sha256(storedImage.sha256())
                .build();
        return feedbackAttachmentRepository.save(attachment);
    }

    private StoredFeedbackImage storeOnDisk(UUID submissionId, MultipartFile image) {
        try {
            return fileStorageService.storeFeedbackImage(submissionId, image);
        } catch (UnsupportedFileTypeException unsupported) {
            throw new FeedbackAttachmentTypeUnsupportedException();
        }
    }
}
