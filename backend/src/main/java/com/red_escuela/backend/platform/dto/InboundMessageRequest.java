package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.model.InboundMessage;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.UUID;

public record InboundMessageRequest(
        @NotNull UUID messageId,
        @NotBlank @Size(max = 40) String type,
        @NotNull @Min(1) Integer schemaVersion,
        @NotNull LocalDateTime createdAt,
        @NotNull JsonNode payload) {

    public InboundMessage toDomain() {
        return new InboundMessage(messageId, type, schemaVersion, createdAt, payload);
    }
}
