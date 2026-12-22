package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.dto.StudentSort;
import com.red_escuela.backend.shared.domain.StatusType;

public record ListStudentsCommand(StatusType status, String onboardingStatus, String search,
                                  int page, int size, boolean includeWithdrawalReason, String cohort, boolean withoutCohort,
                                  boolean missingDocuments, String career, StudentSort sort) {

    public ListStudentsCommand(StatusType status, String onboardingStatus, String search,
                               int page, int size, boolean includeWithdrawalReason, String cohort, boolean withoutCohort,
                               boolean missingDocuments) {
        this(status, onboardingStatus, search, page, size, includeWithdrawalReason, cohort, withoutCohort,
                missingDocuments, null, StudentSort.defaultSort());
    }
}
