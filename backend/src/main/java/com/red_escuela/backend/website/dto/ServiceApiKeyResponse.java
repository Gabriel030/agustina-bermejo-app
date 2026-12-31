package com.red_escuela.backend.website.dto;

import com.red_escuela.backend.website.domain.ServiceApiKeySummary;
import com.red_escuela.backend.website.domain.ServiceKeyScope;
import java.time.LocalDateTime;

public record ServiceApiKeyResponse(String keyId, String name, ServiceKeyScope scope, LocalDateTime createdAt,
                                    LocalDateTime expiresAt, LocalDateTime revokedAt, LocalDateTime lastUsedAt,
                                    boolean active, boolean expiresSoon) {

    public static ServiceApiKeyResponse of(ServiceApiKeySummary key) {
        return new ServiceApiKeyResponse(key.keyId(), key.name(), key.scope(), key.createdAt(), key.expiresAt(),
                key.revokedAt(), key.lastUsedAt(), key.active(), key.expiresSoon());
    }
}
