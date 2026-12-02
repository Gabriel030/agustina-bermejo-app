package com.red_escuela.backend.dataimport.usecase;

import com.red_escuela.backend.dataimport.dto.ImportBatchResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListImportBatchesUseCase {
    PageResponse<ImportBatchResponse> list(int page, int size);
}
