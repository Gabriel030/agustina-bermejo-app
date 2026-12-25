package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.feedback.domain.FeedbackAttachmentReceipt;

import java.util.UUID;

public record FeedbackAttachmentReceiptResponse(UUID messageId, int position, boolean alreadyStored) {

    public static FeedbackAttachmentReceiptResponse of(FeedbackAttachmentReceipt receipt) {
        return new FeedbackAttachmentReceiptResponse(receipt.messageId(), receipt.position(), receipt.alreadyStored());
    }
}
