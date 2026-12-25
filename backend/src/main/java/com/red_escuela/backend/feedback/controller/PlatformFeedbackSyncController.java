package com.red_escuela.backend.feedback.controller;

import com.red_escuela.backend.feedback.domain.FeedbackAttachmentReceipt;
import com.red_escuela.backend.feedback.domain.ReceiveFeedbackAttachmentCommand;
import com.red_escuela.backend.feedback.dto.FeedbackAttachmentReceiptResponse;
import com.red_escuela.backend.feedback.exception.FeedbackAttachmentTooLargeException;
import com.red_escuela.backend.feedback.policy.FeedbackSubmissionPolicy;
import com.red_escuela.backend.feedback.usecase.attachment.ReceiveFeedbackAttachmentUseCase;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.UUID;

@RestController
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackSyncController {

    private static final String CREDENTIAL_HEADER = "X-Institute-Credential";
    private static final String SHA256_HEADER = "X-Content-Sha256";

    private final ReceiveFeedbackAttachmentUseCase receiveFeedbackAttachmentUseCase;

    public PlatformFeedbackSyncController(ReceiveFeedbackAttachmentUseCase receiveFeedbackAttachmentUseCase) {
        this.receiveFeedbackAttachmentUseCase = receiveFeedbackAttachmentUseCase;
    }

    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "La imagen quedó guardada", content = @Content(schema = @Schema(implementation = FeedbackAttachmentReceiptResponse.class))),
            @ApiResponse(responseCode = "200", description = "La imagen ya estaba guardada", content = @Content(schema = @Schema(implementation = FeedbackAttachmentReceiptResponse.class)))
    })
    @PutMapping("/platform-sync/feedback/{messageId}/attachments/{position}")
    public ResponseEntity<FeedbackAttachmentReceiptResponse> receiveFeedbackAttachment(
            @RequestHeader(value = CREDENTIAL_HEADER, required = false) String credential,
            @RequestHeader(value = HttpHeaders.CONTENT_TYPE, required = false) String contentType,
            @RequestHeader(value = SHA256_HEADER, required = false) String sha256,
            @PathVariable UUID messageId,
            @PathVariable int position,
            HttpServletRequest request) throws IOException {
        byte[] content = readBoundedBody(request);
        ReceiveFeedbackAttachmentCommand command = new ReceiveFeedbackAttachmentCommand(credential, messageId, position, contentType, sha256, content);
        FeedbackAttachmentReceipt receipt = receiveFeedbackAttachmentUseCase.receiveFeedbackAttachment(command);
        HttpStatus status = receipt.alreadyStored() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(FeedbackAttachmentReceiptResponse.of(receipt));
    }

    private static byte[] readBoundedBody(HttpServletRequest request) throws IOException {
        long maxBytes = FeedbackSubmissionPolicy.MAX_IMAGE_BYTES;
        if (request.getContentLengthLong() > maxBytes) {
            throw new FeedbackAttachmentTooLargeException();
        }
        byte[] content = request.getInputStream().readNBytes((int) maxBytes + 1);
        if (content.length > maxBytes) {
            throw new FeedbackAttachmentTooLargeException();
        }
        return content;
    }
}
