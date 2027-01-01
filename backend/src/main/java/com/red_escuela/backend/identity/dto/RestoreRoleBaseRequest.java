package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RestoreRoleBaseRequest(
        @NotBlank @Size(max = 500) String reason,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean sensitiveConfirmed) {
}
