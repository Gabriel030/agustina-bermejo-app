package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.PersonPermissionEffect;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record GrantPersonPermissionRequest(
        @NotBlank @Size(max = 100) String role,
        @NotBlank @Size(max = 150) String permission,
        @NotNull PersonPermissionEffect effect,
        @NotBlank @Size(min = 10, max = 500) String reason,
        LocalDateTime expiresAt,
        Boolean sensitiveConfirmed) {

    public GrantPersonPermissionRequest {
        reason = reason == null ? null : reason.trim();
    }
}
