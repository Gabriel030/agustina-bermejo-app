package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.StudentSexFilter;
import com.red_escuela.backend.identity.exception.StudentAgeRangeInvalidException;
import com.red_escuela.backend.shared.domain.StatusType;

public record StudentSearchFilters(StatusType status, String onboardingStatus, String search, String cohort,
                                   boolean withoutCohort, boolean missingDocuments, String career, Long programId,
                                   String enrollmentStatus, Integer ageFrom, Integer ageTo,
                                   StudentSexFilter sex) {

    public StudentSearchFilters {
        if (isNegative(ageFrom) || isNegative(ageTo) || (ageFrom != null && ageTo != null && ageFrom > ageTo)) {
            throw new StudentAgeRangeInvalidException(ageFrom, ageTo);
        }
    }

    private static boolean isNegative(Integer age) {
        return age != null && age < 0;
    }
}
