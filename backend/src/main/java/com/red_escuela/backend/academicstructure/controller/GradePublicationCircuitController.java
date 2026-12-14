package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.ChangeGradePublicationCircuitRequest;
import com.red_escuela.backend.academicstructure.dto.CourseSubjectResponse;
import com.red_escuela.backend.academicstructure.dto.SubjectResponse;
import com.red_escuela.backend.academicstructure.usecase.ChangeCourseSubjectGradePublicationCircuitUseCase;
import com.red_escuela.backend.academicstructure.usecase.ChangeSubjectGradePublicationCircuitUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GradePublicationCircuitController {

    private final ChangeSubjectGradePublicationCircuitUseCase changeSubjectCircuit;
    private final ChangeCourseSubjectGradePublicationCircuitUseCase changeCourseSubjectCircuit;

    public GradePublicationCircuitController(ChangeSubjectGradePublicationCircuitUseCase changeSubjectCircuit,
                                             ChangeCourseSubjectGradePublicationCircuitUseCase changeCourseSubjectCircuit) {
        this.changeSubjectCircuit = changeSubjectCircuit;
        this.changeCourseSubjectCircuit = changeCourseSubjectCircuit;
    }

    @PutMapping("/subjects/{id}/grade-publication-circuit")
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public SubjectResponse changeSubject(@PathVariable Long id, @Valid @RequestBody ChangeGradePublicationCircuitRequest request) {
        return changeSubjectCircuit.execute(id, request);
    }

    @PutMapping("/course-subjects/{id}/grade-publication-circuit")
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public CourseSubjectResponse changeCourseSubject(@PathVariable Long id, @Valid @RequestBody ChangeGradePublicationCircuitRequest request) {
        return changeCourseSubjectCircuit.execute(id, request);
    }
}
