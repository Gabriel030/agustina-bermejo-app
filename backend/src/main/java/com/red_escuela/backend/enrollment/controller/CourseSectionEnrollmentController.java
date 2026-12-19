package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.enrollment.dto.CourseSectionEnrollmentResponse;
import com.red_escuela.backend.enrollment.usecase.coursesectionenrollment.ListCourseSectionEnrollmentsUseCase;
import org.springframework.http.HttpStatus;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CourseSectionEnrollmentController {
    private final ListCourseSectionEnrollmentsUseCase listCourseSectionEnrollments;

    public CourseSectionEnrollmentController(ListCourseSectionEnrollmentsUseCase listCourseSectionEnrollments) {
        this.listCourseSectionEnrollments = listCourseSectionEnrollments;
    }

    @GetMapping("/course-enrollments/{id}/section-enrollments")
    @RequiresPermission(code = "enrollment.read_course_enrollments")
    public List<CourseSectionEnrollmentResponse> listByEnrollment(@PathVariable Long id) {
        return listCourseSectionEnrollments.list(id);
    }
}
