package com.red_escuela.backend.enrollment.usecase.programenrollment;

import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentResponse;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentCohortCompletion;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CompleteProgramEnrollmentCohortService implements CompleteProgramEnrollmentCohortUseCase {

    private final ProgramEnrollmentCohortCompletion cohortCompletion;

    public CompleteProgramEnrollmentCohortService(ProgramEnrollmentCohortCompletion cohortCompletion) {
        this.cohortCompletion = cohortCompletion;
    }

    @Override
    public ProgramEnrollmentResponse complete(Long programEnrollmentId) {
        return cohortCompletion.complete(programEnrollmentId);
    }
}
