package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.MoneyAccess;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateRoleRequest(
        @NotBlank @Size(max = 60) String label,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255) String description,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 30) String code,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String copyFromRole,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 500) Set<@NotBlank String> permissionCodes,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean teaches,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean admitsPreceptorAssignment,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean assignableAsOwner,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) MoneyAccess moneyAccess,
        @NotBlank @Size(max = 500) String reason,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean sensitiveConfirmed) {
}
