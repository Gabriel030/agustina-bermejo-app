package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MfaDisableRequest(@Size(max = 255) String currentPassword, @NotBlank @Size(max = 32) String code) {
}
