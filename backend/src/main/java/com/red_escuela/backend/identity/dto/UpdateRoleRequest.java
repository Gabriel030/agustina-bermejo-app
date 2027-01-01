package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.MoneyAccess;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateRoleRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(min = 1, max = 60) String label,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Size(max = 255) String description,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean teaches,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean admitsPreceptorAssignment,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean assignableAsOwner,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) MoneyAccess moneyAccess,
        @NotNull Long version,
        @NotBlank @Size(max = 500) String reason) {
}
