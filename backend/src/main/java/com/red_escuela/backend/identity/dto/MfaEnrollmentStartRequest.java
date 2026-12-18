package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MfaEnrollmentStartRequest(@NotBlank @Size(max = 100) String challenge) {
}
