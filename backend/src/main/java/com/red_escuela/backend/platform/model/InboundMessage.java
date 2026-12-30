package com.red_escuela.backend.platform.model;

import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.UUID;

public record InboundMessage(UUID messageId, String type, int schemaVersion, LocalDateTime createdAt, JsonNode payload) {
}
