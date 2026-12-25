package com.red_escuela.backend.feedback.domain;

import java.util.UUID;

public record ReceiveFeedbackAttachmentCommand(String credential, UUID messageId, int position, String contentType, String declaredSha256, byte[] content) {
}
