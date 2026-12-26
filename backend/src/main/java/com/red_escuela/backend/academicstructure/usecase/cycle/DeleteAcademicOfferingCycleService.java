package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.service.AcademicOfferingCycleEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class DeleteAcademicOfferingCycleService implements DeleteAcademicOfferingCycleUseCase {

    private final AcademicOfferingCycleEditor cycleEditor;

    public DeleteAcademicOfferingCycleService(AcademicOfferingCycleEditor cycleEditor) {
        this.cycleEditor = cycleEditor;
    }

    @Override
    public void delete(Long cycleId) {
        cycleEditor.delete(cycleId);
    }
}
