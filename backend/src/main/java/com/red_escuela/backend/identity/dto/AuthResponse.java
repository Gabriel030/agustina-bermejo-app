package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record AuthResponse(
        String accessToken,
        long expiresIn,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) boolean mustChangePassword,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) boolean relockEnabled) {

    public AuthResponse(String accessToken, long expiresIn) {
        this(accessToken, expiresIn, false, false);
    }

    public static AuthResponse from(AuthTokens tokens) {
        return new AuthResponse(tokens.accessToken(), tokens.expiresIn(), tokens.mustChangePassword(),
                tokens.relockEnabled());
    }
}
