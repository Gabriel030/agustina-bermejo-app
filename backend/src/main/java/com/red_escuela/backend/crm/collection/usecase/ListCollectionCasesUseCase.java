package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.domain.CollectionCaseFilter;
import com.red_escuela.backend.crm.collection.domain.CollectionCaseSort;
import com.red_escuela.backend.crm.collection.dto.CollectionCaseRowResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListCollectionCasesUseCase {

    PageResponse<CollectionCaseRowResponse> listCollectionCases(CollectionCaseFilter filter, CollectionCaseSort sort, int page, int size);
}
