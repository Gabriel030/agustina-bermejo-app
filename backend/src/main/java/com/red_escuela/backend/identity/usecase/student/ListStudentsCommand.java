package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.dto.StudentSort;
import com.red_escuela.backend.identity.dto.StudentSexFilter;
import com.red_escuela.backend.identity.specialist.StudentSearchFilters;
import com.red_escuela.backend.shared.domain.StatusType;

public record ListStudentsCommand(StatusType status, String onboardingStatus, String search, String cohort,
                                  boolean withoutCohort, boolean missingDocuments, String career, Long programId,
                                  String enrollmentStatus, Integer ageFrom, Integer ageTo,
                                  StudentSexFilter sex, int page, int size, boolean includeWithdrawalReason,
                                  StudentSort sort) {

    public ListStudentsCommand(StatusType status, String onboardingStatus, String search,
                               int page, int size, boolean includeWithdrawalReason, String cohort, boolean withoutCohort,
                               boolean missingDocuments) {
        this(status, onboardingStatus, search, cohort, withoutCohort, missingDocuments, null, null, null, null, null,
                null, page, size, includeWithdrawalReason, StudentSort.defaultSort());
    }

    public StudentSearchFilters filters() {
        return new StudentSearchFilters(status, onboardingStatus, search, cohort, withoutCohort, missingDocuments,
                career, programId, enrollmentStatus, ageFrom, ageTo, sex);
    }
}
