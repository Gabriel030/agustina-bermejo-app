package com.red_escuela.backend.enrollment.usecase.programenrollment;

import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentCohortSuggestionResponse;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentCohortCompletion;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SuggestProgramEnrollmentCohortService implements SuggestProgramEnrollmentCohortUseCase {

    private final ProgramEnrollmentCohortCompletion cohortCompletion;

    public SuggestProgramEnrollmentCohortService(ProgramEnrollmentCohortCompletion cohortCompletion) {
        this.cohortCompletion = cohortCompletion;
    }

    @Override
    public ProgramEnrollmentCohortSuggestionResponse suggest(Long programEnrollmentId) {
        return cohortCompletion.suggest(programEnrollmentId);
    }
}
