package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.ChangeGradePublicationCircuitRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectResponse;
import com.red_escuela.backend.academicstructure.service.SubjectService;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeSubjectGradePublicationCircuitService implements ChangeSubjectGradePublicationCircuitUseCase {

    private final SubjectService subjectService;

    public ChangeSubjectGradePublicationCircuitService(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @Override
    public SubjectResponse execute(Long id, ChangeGradePublicationCircuitRequest request) {
        return subjectService.changeGradePublicationCircuit(id, request);
    }
}
