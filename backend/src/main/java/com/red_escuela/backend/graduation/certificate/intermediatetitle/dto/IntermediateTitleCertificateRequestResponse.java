package com.red_escuela.backend.graduation.certificate.intermediatetitle.dto;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequestChannel;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequestStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record IntermediateTitleCertificateRequestResponse(
        Long id,
        Long studentId,
        String studentName,
        Long programEnrollmentId,
        Long intermediateTitleId,
        String titleName,
        IntermediateTitleCertificateRequestStatus status,
        IntermediateTitleCertificateRequestChannel channel,
        boolean partialTranscriptRequested,
        LocalDateTime requestedAt,
        @Schema(nullable = true) Long certificateId,
        @Schema(nullable = true) String rejectionReason,
        @Schema(nullable = true) LocalDateTime resolvedAt) {
}
