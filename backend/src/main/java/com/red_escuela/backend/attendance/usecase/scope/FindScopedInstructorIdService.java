package com.red_escuela.backend.attendance.usecase.scope;

import com.red_escuela.backend.attendance.specialist.ScopedInstructorIdFinder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class FindScopedInstructorIdService implements FindScopedInstructorIdUseCase {
    private final ScopedInstructorIdFinder scopedInstructorIdFinder;

    public FindScopedInstructorIdService(ScopedInstructorIdFinder scopedInstructorIdFinder) {
        this.scopedInstructorIdFinder = scopedInstructorIdFinder;
    }

    @Override
    public Long findScopedInstructorId() {
        return scopedInstructorIdFinder.instructorIdWhenScoped();
    }
}
