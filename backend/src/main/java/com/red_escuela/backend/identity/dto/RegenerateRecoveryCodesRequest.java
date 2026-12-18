package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegenerateRecoveryCodesRequest(@NotBlank @Size(max = 32) String code) {
}
