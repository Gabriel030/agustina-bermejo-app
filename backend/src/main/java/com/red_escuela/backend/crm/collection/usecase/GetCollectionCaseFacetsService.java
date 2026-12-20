package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.domain.CollectionCaseFilter;
import com.red_escuela.backend.crm.collection.dto.CollectionCaseFacetsResponse;
import com.red_escuela.backend.crm.collection.specialist.CollectionBoardReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetCollectionCaseFacetsService implements GetCollectionCaseFacetsUseCase {

    private final CollectionBoardReader reader;

    public GetCollectionCaseFacetsService(CollectionBoardReader reader) {
        this.reader = reader;
    }

    @Override
    public CollectionCaseFacetsResponse getCollectionCaseFacets(CollectionCaseFilter filter) {
        return reader.facets(filter);
    }
}
