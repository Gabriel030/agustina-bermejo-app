package com.red_escuela.backend.academicstructure.usecase.curriculumplan;

import com.red_escuela.backend.academicstructure.service.IntermediateTitleRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class DeactivateIntermediateTitleService implements DeactivateIntermediateTitleUseCase {

    private final IntermediateTitleRecorder recorder;

    public DeactivateIntermediateTitleService(IntermediateTitleRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public void deactivateIntermediateTitle(Long planId, Long titleId) {
        recorder.deactivate(planId, titleId);
    }
}
