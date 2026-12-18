package com.red_escuela.backend.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RequestInstituteFeatureChangeRequest(@NotNull Boolean enabled, @NotBlank @Size(max = 500) String reason) {
}
