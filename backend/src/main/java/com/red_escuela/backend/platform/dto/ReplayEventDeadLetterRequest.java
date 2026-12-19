package com.red_escuela.backend.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReplayEventDeadLetterRequest(@NotBlank @Size(min = 5, max = 500) String reason) {
}
