package com.red_escuela.backend.enrollment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record InformativeSessionRegistrantResponse(Long id, String displayName, String email, LocalDateTime registeredAt,
                                                   boolean emailVerified, boolean attended, boolean isProspect,
                                                   @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime nextResendAt) {
}
