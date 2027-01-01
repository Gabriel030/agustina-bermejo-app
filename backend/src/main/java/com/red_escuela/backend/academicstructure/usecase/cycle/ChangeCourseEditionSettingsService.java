package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCourseEditionRequest;
import com.red_escuela.backend.academicstructure.service.CourseEditionSettingsTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeCourseEditionSettingsService implements ChangeCourseEditionSettingsUseCase {

    private final CourseEditionSettingsTransaction courseEditionSettingsTransaction;

    public ChangeCourseEditionSettingsService(CourseEditionSettingsTransaction courseEditionSettingsTransaction) {
        this.courseEditionSettingsTransaction = courseEditionSettingsTransaction;
    }

    @Override
    public AcademicOfferingCycleResponse changeCourseEditionSettings(Long cycleId, UpdateCourseEditionRequest request) {
        return courseEditionSettingsTransaction.change(cycleId, request);
    }
}
