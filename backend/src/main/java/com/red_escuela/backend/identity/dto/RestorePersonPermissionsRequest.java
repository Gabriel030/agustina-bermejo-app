package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RestorePersonPermissionsRequest(
        @NotBlank @Size(max = 100) String role,
        @NotBlank @Size(min = 10, max = 500) String reason,
        Boolean sensitiveConfirmed) {

    public RestorePersonPermissionsRequest {
        reason = reason == null ? null : reason.trim();
    }
}
