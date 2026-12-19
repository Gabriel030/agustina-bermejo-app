package com.red_escuela.backend.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegenerateInstituteCredentialRequest(@NotBlank @Size(min = 10, max = 500) String reason) {
}
