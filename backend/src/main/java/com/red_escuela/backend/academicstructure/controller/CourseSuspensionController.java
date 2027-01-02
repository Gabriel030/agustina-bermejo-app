package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.CourseSuspensionPreviewResponse;
import com.red_escuela.backend.academicstructure.dto.SuspendCourseRequest;
import com.red_escuela.backend.academicstructure.usecase.cycle.PreviewCourseSuspensionUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.SuspendCourseEditionUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CourseSuspensionController {

    private final PreviewCourseSuspensionUseCase previewSuspension;
    private final SuspendCourseEditionUseCase suspendCourse;

    public CourseSuspensionController(PreviewCourseSuspensionUseCase previewSuspension, SuspendCourseEditionUseCase suspendCourse) {
        this.previewSuspension = previewSuspension;
        this.suspendCourse = suspendCourse;
    }

    @GetMapping("/academic-offering-cycles/{id}/suspension-preview")
    @RequiresPermission(code = "academicstructure.manage_offering_cycle")
    public CourseSuspensionPreviewResponse previewCourseSuspension(@PathVariable Long id) {
        return previewSuspension.previewCourseSuspension(id);
    }

    @PostMapping("/academic-offering-cycles/{id}/suspend")
    @RequiresPermission(code = "academicstructure.manage_offering_cycle")
    public AcademicOfferingCycleResponse suspendCourseEdition(@PathVariable Long id, @Valid @RequestBody SuspendCourseRequest request) {
        return suspendCourse.suspendCourseEdition(id, request.reason());
    }
}
