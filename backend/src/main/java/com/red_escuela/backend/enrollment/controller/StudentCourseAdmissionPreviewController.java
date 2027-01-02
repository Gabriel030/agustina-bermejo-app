package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.enrollment.dto.CourseAdmissionPreviewResponse;
import com.red_escuela.backend.enrollment.usecase.courseenrollment.PreviewCourseAdmissionUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.shared.module.HidesPricesWhenBillingOff;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@HidesPricesWhenBillingOff
public class StudentCourseAdmissionPreviewController {
    private final PreviewCourseAdmissionUseCase previewCourseAdmissionUseCase;

    public StudentCourseAdmissionPreviewController(PreviewCourseAdmissionUseCase previewCourseAdmissionUseCase) {
        this.previewCourseAdmissionUseCase = previewCourseAdmissionUseCase;
    }

    @GetMapping("/students/{id}/course-enrollment-preview")
    @RequiresPermission(code = "enrollment.create_course_enrollment")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "COURSE_EDITION_NOT_AVAILABLE"),
            @ApiResponse(responseCode = "404", description = "COURSE_NOT_FOUND"),
            @ApiResponse(responseCode = "409", description = "COURSE_ADMISSION_CHARGE_REJECTED, COURSE_ADMISSION_ALREADY_CHARGED")})
    public CourseAdmissionPreviewResponse previewStudentCourseEnrollment(@PathVariable Long id, @RequestParam Long courseId,
            @RequestParam(required = false) Long academicOfferingCycleId) {
        return previewCourseAdmissionUseCase.preview(id, courseId, academicOfferingCycleId);
    }
}
