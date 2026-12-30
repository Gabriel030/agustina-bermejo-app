package com.red_escuela.backend.platform.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.red_escuela.backend.platform.model.MessageRejectionReason;
import com.red_escuela.backend.platform.domain.InboundMessageResult;
import com.red_escuela.backend.platform.domain.MessageReceiptStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

public record InboundMessageResultResponse(
        UUID messageId,
        MessageReceiptStatus status,
        @JsonInclude(JsonInclude.Include.NON_NULL) @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) MessageRejectionReason reason) {

    public static InboundMessageResultResponse of(InboundMessageResult result) {
        return new InboundMessageResultResponse(result.messageId(), result.status(), result.reason());
    }
}
