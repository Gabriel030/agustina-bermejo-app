package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.CourseWithdrawalRequest;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record MyCourseWithdrawalRequestResponse(
        Long id, Long courseEnrollmentId, String status, @Schema(nullable = true) String reason,
        LocalDateTime requestedAt, @Schema(nullable = true) LocalDateTime resolvedAt,
        @Schema(nullable = true) String rejectionReason) {

    public static MyCourseWithdrawalRequestResponse from(CourseWithdrawalRequest request) {
        return new MyCourseWithdrawalRequestResponse(request.getId(), request.getCourseEnrollment().getId(),
                request.getStatus().name(), request.getReason(), request.getRequestedAt(), request.getResolvedAt(),
                request.getRejectionReason());
    }
}
