package com.red_escuela.backend.reports.usecase.statusmatrix;

import com.red_escuela.backend.reports.dto.StatusMatrixResponse;

public interface GetStatusMatrixUseCase {

    StatusMatrixResponse getStatusMatrix(StatusMatrixFilter filter, int page, int size);
}
