package com.red_escuela.backend.graduation.certificate.intermediatetitle.dto;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record IntermediateTitleCertificateResponse(
        Long id,
        String code,
        Long studentId,
        String studentName,
        Long programEnrollmentId,
        Long intermediateTitleId,
        String titleName,
        @Schema(nullable = true) String resolution,
        String programName,
        IntermediateTitleCertificateStatus status,
        @Schema(nullable = true) LocalDate eligibleSince,
        LocalDateTime issuedAt,
        @Schema(nullable = true) LocalDateTime revokedAt,
        String verificationUrl) {
}
