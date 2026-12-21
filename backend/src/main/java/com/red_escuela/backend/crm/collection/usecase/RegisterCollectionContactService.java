package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionContactResponse;
import com.red_escuela.backend.crm.collection.dto.RegisterCollectionContactRequest;
import com.red_escuela.backend.crm.collection.specialist.CollectionCaseReader;
import com.red_escuela.backend.crm.collection.specialist.CollectionContactRegistrar;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RegisterCollectionContactService implements RegisterCollectionContactUseCase {

    private final CollectionContactRegistrar registrar;
    private final CollectionCaseReader reader;

    public RegisterCollectionContactService(CollectionContactRegistrar registrar, CollectionCaseReader reader) {
        this.registrar = registrar;
        this.reader = reader;
    }

    @Override
    public CollectionContactResponse registerCollectionContact(Long studentId, RegisterCollectionContactRequest request) {
        Long contactId = registrar.register(studentId, request);
        return reader.contact(studentId, contactId);
    }
}
