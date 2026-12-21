package com.red_escuela.backend.academicstructure.usecase.academicresolution;

import com.red_escuela.backend.academicstructure.dto.AcademicResolutionResponse;
import com.red_escuela.backend.academicstructure.service.AcademicResolutionReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetAcademicResolutionService implements GetAcademicResolutionUseCase {

    private final AcademicResolutionReader reader;

    public GetAcademicResolutionService(AcademicResolutionReader reader) {
        this.reader = reader;
    }

    @Override
    public AcademicResolutionResponse getAcademicResolution(Long id) {
        return reader.get(id);
    }
}
