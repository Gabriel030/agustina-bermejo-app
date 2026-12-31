package com.red_escuela.backend.enrollment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectCourseWithdrawalRequest(@NotBlank @Size(max = 500) String reason) {
}
