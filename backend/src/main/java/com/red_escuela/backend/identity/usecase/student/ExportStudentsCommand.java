package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.dto.StudentSexFilter;
import com.red_escuela.backend.identity.specialist.StudentSearchFilters;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.export.ExportFormat;

public record ExportStudentsCommand(StatusType status, String onboardingStatus, String search, String cohort,
                                    boolean withoutCohort, boolean missingDocuments, String career, Long programId,
                                    String enrollmentStatus, Integer ageFrom, Integer ageTo,
                                    StudentSexFilter sex, ExportFormat format, boolean includePersonalData) {

    public StudentSearchFilters filters() {
        return new StudentSearchFilters(status, onboardingStatus, search, cohort, withoutCohort, missingDocuments,
                career, programId, enrollmentStatus, ageFrom, ageTo, sex);
    }
}
