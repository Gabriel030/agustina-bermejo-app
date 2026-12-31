package com.red_escuela.backend.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record StaffSectionsResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<StaffSectionResponse> current,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<StaffSectionResponse> past) {
}
