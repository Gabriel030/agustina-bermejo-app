package com.red_escuela.backend.platform.domain;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;

public record OutboundMessage(UUID messageId, String type, int schemaVersion, LocalDateTime createdAt, String payloadJson) {

    private static final int ENVELOPE_OVERHEAD_BYTES = 200;

    public int sizeInBytes() {
        return payloadJson.getBytes(StandardCharsets.UTF_8).length + ENVELOPE_OVERHEAD_BYTES;
    }
}
