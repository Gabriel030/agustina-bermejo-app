package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.academicstructure.api.CurrentInstructorIdFinder;
import com.red_escuela.backend.shared.scope.DataScopeResolver;
import org.springframework.stereotype.Service;

@Service
public class ScopedInstructorIdFinder {

    public static final String ACCESS_ALL_SECTIONS_PERMISSION = "attendance.access_all_sections";
    public static final Long NO_INSTRUCTOR_ID = -1L;

    private final DataScopeResolver dataScopeResolver;
    private final CurrentInstructorIdFinder currentInstructorIdFinder;

    public ScopedInstructorIdFinder(DataScopeResolver dataScopeResolver,
                                    CurrentInstructorIdFinder currentInstructorIdFinder) {
        this.dataScopeResolver = dataScopeResolver;
        this.currentInstructorIdFinder = currentInstructorIdFinder;
    }

    public Long instructorIdWhenScoped() {
        if (dataScopeResolver.hasUnrestrictedAccess(ACCESS_ALL_SECTIONS_PERMISSION)) {
            return null;
        }
        return currentInstructorIdFinder.findCurrentInstructorId().orElse(NO_INSTRUCTOR_ID);
    }
}
