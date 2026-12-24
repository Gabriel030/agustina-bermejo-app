package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.specialist.StudentSearchFilters;
import com.red_escuela.backend.identity.dto.StudentSort;
import com.red_escuela.backend.shared.domain.StatusType;

public record ListStudentsCommand(StudentSearchFilters filters, int page, int size, boolean includeWithdrawalReason,
                                  StudentSort sort) {

    public ListStudentsCommand(StatusType status, String onboardingStatus, String search,
                               int page, int size, boolean includeWithdrawalReason, String cohort, boolean withoutCohort,
                               boolean missingDocuments) {
        this(new StudentSearchFilters(status, onboardingStatus, search, cohort, withoutCohort, missingDocuments, null,
                null, null, null, null, null), page, size, includeWithdrawalReason, StudentSort.defaultSort());
    }
}
