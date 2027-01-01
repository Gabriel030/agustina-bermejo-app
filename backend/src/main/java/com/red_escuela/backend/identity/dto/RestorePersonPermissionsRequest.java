package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RestorePersonPermissionsRequest(
        @NotBlank @Size(max = 100) String role,
        @NotBlank @Size(min = 10, max = 500) String reason,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean sensitiveConfirmed) {

    public RestorePersonPermissionsRequest {
        reason = reason == null ? null : reason.trim();
    }
}
