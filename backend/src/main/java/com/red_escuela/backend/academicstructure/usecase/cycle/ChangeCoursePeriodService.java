package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCoursePeriodRequest;
import com.red_escuela.backend.academicstructure.service.ChangeCoursePeriodTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeCoursePeriodService implements ChangeCoursePeriodUseCase {

    private final ChangeCoursePeriodTransaction changeCoursePeriodTransaction;

    public ChangeCoursePeriodService(ChangeCoursePeriodTransaction changeCoursePeriodTransaction) {
        this.changeCoursePeriodTransaction = changeCoursePeriodTransaction;
    }

    @Override
    public AcademicOfferingCycleResponse changeCoursePeriod(Long cycleId, UpdateCoursePeriodRequest request) {
        return changeCoursePeriodTransaction.change(cycleId, request);
    }
}
