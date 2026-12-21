package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

public record PasskeyListResponse(boolean requireMfaCode, boolean mfaEnabled, boolean mfaRequiredByRole,
                                  @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime expiresAt,
                                  List<PasskeyItemResponse> items) {
}
