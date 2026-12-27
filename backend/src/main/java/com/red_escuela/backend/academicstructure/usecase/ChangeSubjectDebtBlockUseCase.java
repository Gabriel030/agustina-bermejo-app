package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.ChangeSubjectDebtBlockRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectResponse;

public interface ChangeSubjectDebtBlockUseCase {
    SubjectResponse execute(Long id, ChangeSubjectDebtBlockRequest request);
}
