package com.red_escuela.backend.enrollment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import com.red_escuela.backend.academicstructure.api.CourseEditionDatesView;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.shared.domain.Percentage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

public record MyCourseEnrollmentResponse(
        Long id, Long studentId, Long courseId, String courseName, String status,
        LocalDateTime enrollmentDate, @Schema(nullable = true) LocalDateTime completionDate, @Schema(nullable = true) Percentage progressPercent,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long academicOfferingCycleId,
        @Schema(nullable = true) LocalDate startDate, @Schema(nullable = true) LocalDate endDate,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime paymentDueAt) {

    public static MyCourseEnrollmentResponse from(CourseEnrollment courseEnrollment, Optional<Percentage> progress,
                                                  Optional<CourseEditionDatesView> editionDates) {
        CourseEnrollmentResponse base = CourseEnrollmentResponse.from(courseEnrollment);
        return new MyCourseEnrollmentResponse(
                base.id(), base.studentId(), base.courseId(), base.courseName(), base.status(),
                base.enrollmentDate(), base.completionDate(), progress.orElse(null), base.academicOfferingCycleId(),
                editionDates.map(CourseEditionDatesView::startDate).orElse(null),
                editionDates.map(CourseEditionDatesView::endDate).orElse(null), base.paymentDueAt());
    }
}
