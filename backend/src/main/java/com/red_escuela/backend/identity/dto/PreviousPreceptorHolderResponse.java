package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record PreviousPreceptorHolderResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long personId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String personName) {
}
