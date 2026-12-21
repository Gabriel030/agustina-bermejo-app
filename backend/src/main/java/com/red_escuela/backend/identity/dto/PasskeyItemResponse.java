package com.red_escuela.backend.identity.dto;

import java.time.LocalDateTime;

public record PasskeyItemResponse(Long id, String deviceName, PasskeyDeviceKind deviceKind, LocalDateTime createdAt,
                                  LocalDateTime lastUsedAt, boolean suspect) {
}
