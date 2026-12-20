package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionCaseResponse;
import com.red_escuela.backend.crm.collection.specialist.CollectionCaseKeeper;
import com.red_escuela.backend.crm.collection.specialist.CollectionCaseReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReassignCollectionCaseService implements ReassignCollectionCaseUseCase {

    private final CollectionCaseKeeper keeper;
    private final CollectionCaseReader reader;

    public ReassignCollectionCaseService(CollectionCaseKeeper keeper, CollectionCaseReader reader) {
        this.keeper = keeper;
        this.reader = reader;
    }

    @Override
    public CollectionCaseResponse reassignCollectionCase(Long studentId, Long assigneePersonId, long version) {
        keeper.reassign(studentId, assigneePersonId, version);
        return reader.detail(studentId);
    }
}
