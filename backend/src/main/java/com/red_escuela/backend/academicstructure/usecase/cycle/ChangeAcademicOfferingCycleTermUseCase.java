package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateAcademicOfferingCycleRequest;

public interface ChangeAcademicOfferingCycleTermUseCase {
    AcademicOfferingCycleResponse change(Long cycleId, UpdateAcademicOfferingCycleRequest request);
}
