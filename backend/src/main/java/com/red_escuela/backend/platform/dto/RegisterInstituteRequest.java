package com.red_escuela.backend.platform.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterInstituteRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 255) @Pattern(regexp = "^https?://\\S+$") String webAddress,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Valid CreateInstituteAdminRequest firstAdmin) {
}
