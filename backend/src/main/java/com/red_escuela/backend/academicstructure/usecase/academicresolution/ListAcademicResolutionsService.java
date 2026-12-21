package com.red_escuela.backend.academicstructure.usecase.academicresolution;

import com.red_escuela.backend.academicstructure.dto.AcademicResolutionResponse;
import com.red_escuela.backend.academicstructure.service.AcademicResolutionReader;
import com.red_escuela.backend.shared.UseCase;
import java.util.List;

@UseCase
public class ListAcademicResolutionsService implements ListAcademicResolutionsUseCase {

    private final AcademicResolutionReader reader;

    public ListAcademicResolutionsService(AcademicResolutionReader reader) {
        this.reader = reader;
    }

    @Override
    public List<AcademicResolutionResponse> listAcademicResolutions() {
        return reader.list();
    }
}
