package com.red_escuela.backend.academicstructure.usecase.academicresolution;

import com.red_escuela.backend.academicstructure.dto.AcademicResolutionRequest;
import com.red_escuela.backend.academicstructure.dto.AcademicResolutionResponse;
import com.red_escuela.backend.academicstructure.service.AcademicResolutionRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateAcademicResolutionService implements UpdateAcademicResolutionUseCase {

    private final AcademicResolutionRecorder recorder;

    public UpdateAcademicResolutionService(AcademicResolutionRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public AcademicResolutionResponse updateAcademicResolution(Long id, AcademicResolutionRequest request) {
        return recorder.update(id, request);
    }
}
