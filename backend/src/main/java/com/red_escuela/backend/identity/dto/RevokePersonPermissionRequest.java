package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RevokePersonPermissionRequest(@NotBlank @Size(min = 10, max = 500) String reason) {

    public RevokePersonPermissionRequest {
        reason = reason == null ? null : reason.trim();
    }
}
