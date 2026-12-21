package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record PasskeyItemResponse(Long id, String deviceName, PasskeyDeviceKind deviceKind, LocalDateTime createdAt,
                                  @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime lastUsedAt,
                                  boolean suspect) {
}
