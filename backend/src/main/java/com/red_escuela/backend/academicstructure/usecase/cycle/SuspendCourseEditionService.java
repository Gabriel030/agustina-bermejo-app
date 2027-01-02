package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.service.CourseSuspender;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SuspendCourseEditionService implements SuspendCourseEditionUseCase {

    private final CourseSuspender suspender;

    public SuspendCourseEditionService(CourseSuspender suspender) {
        this.suspender = suspender;
    }

    @Override
    public AcademicOfferingCycleResponse suspendCourseEdition(Long cycleId, String reason) {
        return suspender.suspend(cycleId, reason);
    }
}
