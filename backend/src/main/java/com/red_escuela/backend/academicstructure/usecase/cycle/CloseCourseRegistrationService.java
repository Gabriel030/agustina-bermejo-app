package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.service.CourseRegistrationCloser;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CloseCourseRegistrationService implements CloseCourseRegistrationUseCase {

    private final CourseRegistrationCloser closer;

    public CloseCourseRegistrationService(CourseRegistrationCloser closer) {
        this.closer = closer;
    }

    @Override
    public AcademicOfferingCycleResponse closeCourseRegistration(Long cycleId, String reason) {
        return closer.close(cycleId, reason);
    }
}
