package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackAttachmentView;

public record PlatformFeedbackAttachmentResponse(int position, String contentType, int sizeBytes, PlatformFeedbackAttachmentState state) {

    public static PlatformFeedbackAttachmentResponse of(PlatformFeedbackAttachmentView attachment) {
        PlatformFeedbackAttachmentState state = attachment.uploaded() ? PlatformFeedbackAttachmentState.AVAILABLE : PlatformFeedbackAttachmentState.PENDING;
        return new PlatformFeedbackAttachmentResponse(attachment.position(), attachment.contentType(), attachment.sizeBytes(), state);
    }
}
