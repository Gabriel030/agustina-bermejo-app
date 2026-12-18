package com.red_escuela.backend.graduation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectGraduationRequestRequest(@NotBlank @Size(min = 10, max = 500) String motivo) {
}
