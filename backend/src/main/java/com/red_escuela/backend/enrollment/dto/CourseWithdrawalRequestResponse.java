package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.CourseWithdrawalRequest;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record CourseWithdrawalRequestResponse(
        Long id, Long courseEnrollmentId, Long courseId, String courseName, Long studentId, String studentName,
        String status, @Schema(nullable = true) String reason, LocalDateTime requestedAt,
        @Schema(nullable = true) LocalDateTime resolvedAt, @Schema(nullable = true) String rejectionReason,
        @Schema(nullable = true) LocalDateTime enrollmentDate, long waitingCount) {

    public static CourseWithdrawalRequestResponse from(CourseWithdrawalRequest request, long waitingCount) {
        CourseEnrollment enrollment = request.getCourseEnrollment();
        return new CourseWithdrawalRequestResponse(request.getId(), enrollment.getId(), enrollment.courseId(),
                enrollment.getCourse().getName(), enrollment.getStudent().getId(),
                enrollment.getStudent().getPerson().getName() + " " + enrollment.getStudent().getPerson().getLastname(),
                request.getStatus().name(), request.getReason(), request.getRequestedAt(), request.getResolvedAt(),
                request.getRejectionReason(), enrollment.getEnrollmentDate(), waitingCount);
    }
}
