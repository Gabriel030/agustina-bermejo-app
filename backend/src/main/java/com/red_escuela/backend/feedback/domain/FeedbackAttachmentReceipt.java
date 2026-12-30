package com.red_escuela.backend.feedback.domain;

import java.util.UUID;

public record FeedbackAttachmentReceipt(UUID messageId, int position, boolean alreadyStored) {
}
