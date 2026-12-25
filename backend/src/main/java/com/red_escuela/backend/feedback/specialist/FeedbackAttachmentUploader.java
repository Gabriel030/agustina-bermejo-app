package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.FeedbackAttachmentUploadOutcome;
import com.red_escuela.backend.feedback.domain.FeedbackPendingImage;
import com.red_escuela.backend.platform.api.PanelBinaryUploader;
import com.red_escuela.backend.platform.model.PanelUploadReply;
import com.red_escuela.backend.shared.storage.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class FeedbackAttachmentUploader {

    private static final Logger log = LoggerFactory.getLogger(FeedbackAttachmentUploader.class);
    private static final String SHA256_HEADER = "X-Content-Sha256";

    private final FileStorageService fileStorageService;
    private final PanelBinaryUploader panelBinaryUploader;

    public FeedbackAttachmentUploader(FileStorageService fileStorageService, PanelBinaryUploader panelBinaryUploader) {
        this.fileStorageService = fileStorageService;
        this.panelBinaryUploader = panelBinaryUploader;
    }

    public FeedbackAttachmentUploadOutcome upload(UUID messageId, FeedbackPendingImage image) {
        try {
            byte[] content = fileStorageService.readBytes(image.storagePath());
            String path = "/platform-sync/feedback/" + messageId + "/attachments/" + image.position();
            PanelUploadReply reply = panelBinaryUploader.putBinary(path, image.contentType(), Map.of(SHA256_HEADER, image.sha256()), content);
            return FeedbackAttachmentUploadOutcome.ofHttpStatus(reply.statusCode(), reply.retryAfter());
        } catch (RuntimeException failure) {
            log.warn("No se pudo subir la imagen {} del feedback {}: {}", image.position(), messageId, failure.getMessage());
            return FeedbackAttachmentUploadOutcome.retryLater(Duration.ZERO);
        }
    }
}
