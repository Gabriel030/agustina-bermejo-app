package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;

public record CourseEnrollmentApplicationResponse(
        Long id,
        Long studentId,
        Long courseId,
        String courseName,
        String paymentStatus,
        String rejectionReason,
        Long courseEnrollmentId,
        String courseEnrollmentStatus) {
    public static CourseEnrollmentApplicationResponse from(CourseEnrollmentApplication application) {
        return new CourseEnrollmentApplicationResponse(
                application.getId(),
                application.getStudent().getId(),
                application.getCourse().getId(),
                application.getCourse().getName(),
                application.getReceiptStatus() == null ? "APPROVED" : application.getReceiptStatus(),
                application.getReceiptRejectionReason(),
                application.getCourseEnrollment() == null ? null : application.getCourseEnrollment().getId(),
                application.getCourseEnrollment() == null ? null : application.getCourseEnrollment().getStatus().name());
    }
}
