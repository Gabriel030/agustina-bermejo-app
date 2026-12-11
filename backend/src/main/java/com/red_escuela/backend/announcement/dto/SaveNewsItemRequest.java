package com.red_escuela.backend.announcement.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SaveNewsItemRequest(
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 400) String body,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Size(max = 500)
        @Pattern(regexp = "^(https://\\S+|/(?!/)\\S*)$") String linkUrl) {
}
