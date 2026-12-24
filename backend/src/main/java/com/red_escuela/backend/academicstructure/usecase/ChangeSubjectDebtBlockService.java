package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.ChangeSubjectDebtBlockRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectResponse;
import com.red_escuela.backend.academicstructure.service.SubjectService;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeSubjectDebtBlockService implements ChangeSubjectDebtBlockUseCase {

    private final SubjectService subjectService;

    public ChangeSubjectDebtBlockService(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @Override
    public SubjectResponse execute(Long id, ChangeSubjectDebtBlockRequest request) {
        return subjectService.changeDebtBlock(id, request);
    }
}
