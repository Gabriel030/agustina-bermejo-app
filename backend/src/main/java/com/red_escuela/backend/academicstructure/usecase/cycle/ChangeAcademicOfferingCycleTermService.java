package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateAcademicOfferingCycleRequest;
import com.red_escuela.backend.academicstructure.service.AcademicOfferingCycleEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeAcademicOfferingCycleTermService implements ChangeAcademicOfferingCycleTermUseCase {

    private final AcademicOfferingCycleEditor cycleEditor;

    public ChangeAcademicOfferingCycleTermService(AcademicOfferingCycleEditor cycleEditor) {
        this.cycleEditor = cycleEditor;
    }

    @Override
    public AcademicOfferingCycleResponse change(Long cycleId, UpdateAcademicOfferingCycleRequest request) {
        return cycleEditor.changeTerm(cycleId, request.termId());
    }
}
