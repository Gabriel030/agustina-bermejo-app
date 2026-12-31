package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCoursePeriodRequest;

public interface ChangeCoursePeriodUseCase {
    AcademicOfferingCycleResponse changeCoursePeriod(Long cycleId, UpdateCoursePeriodRequest request);
}
