package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record RefreshRequest(String refreshToken,
                             @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String activeRole) {
}
