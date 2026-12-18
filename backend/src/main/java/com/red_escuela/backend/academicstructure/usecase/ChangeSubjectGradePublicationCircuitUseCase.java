package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.ChangeGradePublicationCircuitRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectResponse;

public interface ChangeSubjectGradePublicationCircuitUseCase {
    SubjectResponse execute(Long id, ChangeGradePublicationCircuitRequest request);
}
