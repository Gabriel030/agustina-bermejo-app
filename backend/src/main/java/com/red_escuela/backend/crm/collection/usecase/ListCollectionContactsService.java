package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionContactResponse;
import com.red_escuela.backend.crm.collection.specialist.CollectionCaseReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListCollectionContactsService implements ListCollectionContactsUseCase {

    private final CollectionCaseReader reader;

    public ListCollectionContactsService(CollectionCaseReader reader) {
        this.reader = reader;
    }

    @Override
    public PageResponse<CollectionContactResponse> listCollectionContacts(Long studentId, int page, int size) {
        return reader.contacts(studentId, page, size);
    }
}
