package com.red_escuela.backend.enrollment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;

public record CourseEnrollmentApplicationResponse(
        Long id,
        Long studentId,
        Long courseId,
        String courseName,
        String paymentStatus,
        String rejectionReason,
        Long courseEnrollmentId,
        String courseEnrollmentStatus,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long academicOfferingCycleId) {
    public static CourseEnrollmentApplicationResponse from(CourseEnrollmentApplication application) {
        return new CourseEnrollmentApplicationResponse(
                application.getId(),
                application.getStudent().getId(),
                application.getCourse().getId(),
                application.getCourse().getName(),
                application.getReceiptStatus() == null ? "APPROVED" : application.getReceiptStatus(),
                application.getReceiptRejectionReason(),
                application.getCourseEnrollment() == null ? null : application.getCourseEnrollment().getId(),
                application.getCourseEnrollment() == null ? null : application.getCourseEnrollment().getStatus().name(),
                application.getAcademicOfferingCycleId());
    }
}
