package com.red_escuela.backend.enrollment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectProgramEnrollmentApplicationRequest(@NotBlank @Size(min = 10, max = 500) String reason) {
}
