package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.CourseWebContentResponse;

public interface GetCourseWebContentUseCase {
    CourseWebContentResponse execute(Long courseId);
}
