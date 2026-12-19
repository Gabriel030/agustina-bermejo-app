package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.domain.CollectionCaseFilter;
import com.red_escuela.backend.crm.collection.dto.CollectionCaseFacetsResponse;

public interface GetCollectionCaseFacetsUseCase {

    CollectionCaseFacetsResponse getCollectionCaseFacets(CollectionCaseFilter filter);
}
