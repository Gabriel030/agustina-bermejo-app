package com.red_escuela.backend.enrollment.usecase.coursesectionenrollment;

import com.red_escuela.backend.enrollment.dto.CourseSectionEnrollmentResponse;

import java.util.List;

public interface ListCourseSectionEnrollmentsUseCase {
    List<CourseSectionEnrollmentResponse> list(Long courseEnrollmentId);
}
