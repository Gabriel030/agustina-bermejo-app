package com.red_escuela.backend.enrollment.usecase.coursesectionenrollment;

import com.red_escuela.backend.enrollment.dto.CourseSectionEnrollmentResponse;
import com.red_escuela.backend.enrollment.service.CourseSectionEnrollmentService;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListCourseSectionEnrollmentsService implements ListCourseSectionEnrollmentsUseCase {

    private final CourseSectionEnrollmentService courseSectionEnrollmentService;

    public ListCourseSectionEnrollmentsService(CourseSectionEnrollmentService courseSectionEnrollmentService) {
        this.courseSectionEnrollmentService = courseSectionEnrollmentService;
    }

    @Override
    public List<CourseSectionEnrollmentResponse> list(Long courseEnrollmentId) {
        return courseSectionEnrollmentService.listByEnrollment(courseEnrollmentId).stream()
                .map(CourseSectionEnrollmentResponse::from).toList();
    }
}
