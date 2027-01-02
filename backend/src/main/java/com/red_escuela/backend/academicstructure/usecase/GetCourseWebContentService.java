package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.CourseWebContentResponse;
import com.red_escuela.backend.academicstructure.service.CourseWebContentReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetCourseWebContentService implements GetCourseWebContentUseCase {

    private final CourseWebContentReader webContentReader;

    public GetCourseWebContentService(CourseWebContentReader webContentReader) {
        this.webContentReader = webContentReader;
    }

    @Override
    public CourseWebContentResponse execute(Long courseId) {
        return webContentReader.findCourseWebContent(courseId);
    }
}
