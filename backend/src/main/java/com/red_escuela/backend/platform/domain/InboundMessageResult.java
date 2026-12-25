package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.model.MessageRejectionReason;

import java.util.UUID;

public record InboundMessageResult(UUID messageId, MessageReceiptStatus status, MessageRejectionReason reason) {

    public static InboundMessageResult accepted(UUID messageId) {
        return new InboundMessageResult(messageId, MessageReceiptStatus.ACCEPTED, null);
    }

    public static InboundMessageResult duplicate(UUID messageId) {
        return new InboundMessageResult(messageId, MessageReceiptStatus.DUPLICATE, null);
    }

    public static InboundMessageResult rejected(UUID messageId, MessageRejectionReason reason) {
        return new InboundMessageResult(messageId, MessageReceiptStatus.REJECTED, reason);
    }
}
