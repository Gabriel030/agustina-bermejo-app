package com.red_escuela.backend.graduation.certificate.intermediatetitle.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectIntermediateTitleCertificateRequest(@NotBlank @Size(min = 10, max = 500) String reason) {
}
