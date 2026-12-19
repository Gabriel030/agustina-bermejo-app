package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionCaseResponse;
import com.red_escuela.backend.crm.collection.specialist.CollectionCaseKeeper;
import com.red_escuela.backend.crm.collection.specialist.CollectionCaseReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class TakeCollectionCaseService implements TakeCollectionCaseUseCase {

    private final CollectionCaseKeeper keeper;
    private final CollectionCaseReader reader;

    public TakeCollectionCaseService(CollectionCaseKeeper keeper, CollectionCaseReader reader) {
        this.keeper = keeper;
        this.reader = reader;
    }

    @Override
    public CollectionCaseResponse takeCollectionCase(Long studentId) {
        keeper.take(studentId);
        return reader.detail(studentId);
    }
}
