package com.red_escuela.backend.website.domain;

import java.time.LocalDateTime;

public record ServiceApiKeySummary(String keyId, String name, ServiceKeyScope scope, LocalDateTime createdAt,
                                   LocalDateTime expiresAt, LocalDateTime revokedAt, LocalDateTime lastUsedAt,
                                   boolean active, boolean expiresSoon) {
}
