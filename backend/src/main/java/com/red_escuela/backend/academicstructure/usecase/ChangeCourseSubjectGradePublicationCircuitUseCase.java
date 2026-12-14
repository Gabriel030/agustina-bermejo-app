package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.ChangeGradePublicationCircuitRequest;
import com.red_escuela.backend.academicstructure.dto.CourseSubjectResponse;

public interface ChangeCourseSubjectGradePublicationCircuitUseCase {
    CourseSubjectResponse execute(Long id, ChangeGradePublicationCircuitRequest request);
}
