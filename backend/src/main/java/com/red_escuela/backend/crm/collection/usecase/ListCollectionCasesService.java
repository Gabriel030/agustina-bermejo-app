package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.domain.CollectionCaseFilter;
import com.red_escuela.backend.crm.collection.domain.CollectionCaseSort;
import com.red_escuela.backend.crm.collection.dto.CollectionCaseRowResponse;
import com.red_escuela.backend.crm.collection.specialist.CollectionBoardReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListCollectionCasesService implements ListCollectionCasesUseCase {

    private final CollectionBoardReader reader;

    public ListCollectionCasesService(CollectionBoardReader reader) {
        this.reader = reader;
    }

    @Override
    public PageResponse<CollectionCaseRowResponse> listCollectionCases(CollectionCaseFilter filter, CollectionCaseSort sort, int page, int size) {
        return reader.page(filter, sort, page, size);
    }
}
