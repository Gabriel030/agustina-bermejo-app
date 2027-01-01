package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCourseEditionRequest;

public interface ChangeCourseEditionSettingsUseCase {
    AcademicOfferingCycleResponse changeCourseEditionSettings(Long cycleId, UpdateCourseEditionRequest request);
}
