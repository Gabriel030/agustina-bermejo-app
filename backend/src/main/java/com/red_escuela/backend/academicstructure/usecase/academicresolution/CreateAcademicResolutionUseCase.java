package com.red_escuela.backend.academicstructure.usecase.academicresolution;

import com.red_escuela.backend.academicstructure.dto.AcademicResolutionRequest;
import com.red_escuela.backend.academicstructure.dto.AcademicResolutionResponse;

public interface CreateAcademicResolutionUseCase {
    AcademicResolutionResponse createAcademicResolution(AcademicResolutionRequest request);
}
