package com.red_escuela.backend.academicstructure.usecase.academicresolution;

import com.red_escuela.backend.academicstructure.dto.AcademicResolutionResponse;
import java.util.List;

public interface ListAcademicResolutionsUseCase {
    List<AcademicResolutionResponse> listAcademicResolutions();
}
