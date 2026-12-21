package com.red_escuela.backend.academicstructure.usecase.academicresolution;

import com.red_escuela.backend.academicstructure.dto.AcademicResolutionResponse;

public interface GetAcademicResolutionUseCase {
    AcademicResolutionResponse getAcademicResolution(Long id);
}
