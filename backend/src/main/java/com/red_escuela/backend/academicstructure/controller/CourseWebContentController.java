package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.CourseWebContentResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCourseWebContentRequest;
import com.red_escuela.backend.academicstructure.usecase.GetCourseWebContentUseCase;
import com.red_escuela.backend.academicstructure.usecase.UpdateCourseWebContentUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/courses/{courseId}/web-content")
public class CourseWebContentController {

    private final GetCourseWebContentUseCase getWebContent;
    private final UpdateCourseWebContentUseCase updateWebContent;

    public CourseWebContentController(GetCourseWebContentUseCase getWebContent,
            UpdateCourseWebContentUseCase updateWebContent) {
        this.getWebContent = getWebContent;
        this.updateWebContent = updateWebContent;
    }

    @GetMapping
    @RequiresPermission(code = "academicstructure.manage_courses")
    public CourseWebContentResponse get(@PathVariable Long courseId) {
        return getWebContent.execute(courseId);
    }

    @PutMapping
    @RequiresPermission(code = "academicstructure.manage_courses")
    public CourseWebContentResponse update(@PathVariable Long courseId,
            @Valid @RequestBody UpdateCourseWebContentRequest request) {
        return updateWebContent.execute(courseId, request);
    }
}
