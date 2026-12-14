package com.red_escuela.backend.graduation.certificate.intermediatetitle.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RevokeIntermediateTitleCertificateRequest(@NotBlank @Size(max = 500) String reason) {
}
