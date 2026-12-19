package com.red_escuela.backend.billing.mirror.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MarkMirrorExternalPayerRequest(Long programEnrollmentId, @NotBlank @Size(min = 10, max = 500) String reason) {
}
