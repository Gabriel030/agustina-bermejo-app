package com.red_escuela.backend.graduation.certificate.intermediatetitle.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectIntermediateTitleCertificateRequest(@NotBlank @Size(max = 500) String reason) {
}
