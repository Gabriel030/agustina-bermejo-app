package com.red_escuela.backend.announcement.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Set;

public record SaveNewsItemRequest(
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 400) String body,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Size(max = 500)
        @Pattern(regexp = "^(https://\\S+|/(?!/)\\S*)$") String linkUrl,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate visibleFrom,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate visibleUntil,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Size(max = 3) Set<@Pattern(regexp = "ALUMNO|DOCENTE|PRECEPTOR") String> audience) {

    public SaveNewsItemRequest(String title, String body, String linkUrl) {
        this(title, body, linkUrl, null, null, null);
    }
}
