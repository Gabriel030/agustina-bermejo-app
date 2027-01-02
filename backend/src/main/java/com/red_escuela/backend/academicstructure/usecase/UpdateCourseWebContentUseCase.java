package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.CourseWebContentResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCourseWebContentRequest;

public interface UpdateCourseWebContentUseCase {
    CourseWebContentResponse execute(Long courseId, UpdateCourseWebContentRequest request);
}
