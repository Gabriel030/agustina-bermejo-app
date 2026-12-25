package com.red_escuela.backend.platform.domain;

import java.util.List;
import java.util.UUID;

public record OutboundDeliveryReply(List<Result> results) {

    public record Result(UUID messageId, MessageReceiptStatus status, String reason) {
    }
}
