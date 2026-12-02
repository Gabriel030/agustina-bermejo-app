package com.red_escuela.backend.dataimport.usecase;

import com.red_escuela.backend.dataimport.dto.ImportBatchResponse;
import com.red_escuela.backend.dataimport.specialist.ImportBatchReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListImportBatchesService implements ListImportBatchesUseCase {
    private final ImportBatchReader batchReader;

    public ListImportBatchesService(ImportBatchReader batchReader) {
        this.batchReader = batchReader;
    }

    @Override
    public PageResponse<ImportBatchResponse> list(int page, int size) {
        return batchReader.list(page, size);
    }
}
