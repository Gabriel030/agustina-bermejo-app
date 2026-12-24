package com.red_escuela.backend.releasenotes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MarkReleaseSeenRequest(@NotBlank @Size(max = 30) String role, @NotNull @Positive Integer release) {
}
