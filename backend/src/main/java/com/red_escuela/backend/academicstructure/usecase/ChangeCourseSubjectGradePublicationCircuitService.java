package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.ChangeGradePublicationCircuitRequest;
import com.red_escuela.backend.academicstructure.dto.CourseSubjectResponse;
import com.red_escuela.backend.academicstructure.service.CourseSubjectService;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeCourseSubjectGradePublicationCircuitService implements ChangeCourseSubjectGradePublicationCircuitUseCase {

    private final CourseSubjectService courseSubjectService;

    public ChangeCourseSubjectGradePublicationCircuitService(CourseSubjectService courseSubjectService) {
        this.courseSubjectService = courseSubjectService;
    }

    @Override
    public CourseSubjectResponse execute(Long id, ChangeGradePublicationCircuitRequest request) {
        return courseSubjectService.changeGradePublicationCircuit(id, request);
    }
}
