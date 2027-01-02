package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.CourseWebContentResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCourseWebContentRequest;
import com.red_escuela.backend.academicstructure.service.CourseWebContentRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateCourseWebContentService implements UpdateCourseWebContentUseCase {

    private final CourseWebContentRecorder webContentRecorder;

    public UpdateCourseWebContentService(CourseWebContentRecorder webContentRecorder) {
        this.webContentRecorder = webContentRecorder;
    }

    @Override
    public CourseWebContentResponse execute(Long courseId, UpdateCourseWebContentRequest request) {
        return webContentRecorder.recordCourseWebContent(courseId, request);
    }
}
