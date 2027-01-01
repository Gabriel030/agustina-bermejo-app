package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.PersonPermissionEffect;

import java.time.LocalDateTime;

public record PersonPermissionExtensionResponse(
        Long id,
        String role,
        String permission,
        PersonPermissionEffect effect,
        String reason,
        Long grantedBy,
        LocalDateTime grantedAt,
        LocalDateTime expiresAt) {
}
