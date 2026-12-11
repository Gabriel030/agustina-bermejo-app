package com.red_escuela.backend.enrollment.usecase.programenrollment;

import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentResponse;

public interface CompleteProgramEnrollmentCohortUseCase {
    ProgramEnrollmentResponse complete(Long programEnrollmentId);
}
