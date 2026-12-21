package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionCaseResponse;
import com.red_escuela.backend.crm.collection.specialist.CollectionCaseReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetCollectionCaseService implements GetCollectionCaseUseCase {

    private final CollectionCaseReader reader;

    public GetCollectionCaseService(CollectionCaseReader reader) {
        this.reader = reader;
    }

    @Override
    public CollectionCaseResponse getCollectionCase(Long studentId) {
        return reader.detail(studentId);
    }
}
