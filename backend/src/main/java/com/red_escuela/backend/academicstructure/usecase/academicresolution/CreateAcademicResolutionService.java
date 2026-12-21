package com.red_escuela.backend.academicstructure.usecase.academicresolution;

import com.red_escuela.backend.academicstructure.dto.AcademicResolutionRequest;
import com.red_escuela.backend.academicstructure.dto.AcademicResolutionResponse;
import com.red_escuela.backend.academicstructure.service.AcademicResolutionRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateAcademicResolutionService implements CreateAcademicResolutionUseCase {

    private final AcademicResolutionRecorder recorder;

    public CreateAcademicResolutionService(AcademicResolutionRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public AcademicResolutionResponse createAcademicResolution(AcademicResolutionRequest request) {
        return recorder.create(request);
    }
}
