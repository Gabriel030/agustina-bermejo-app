package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionContactResponse;
import com.red_escuela.backend.crm.collection.dto.RegisterCollectionContactRequest;

public interface RegisterCollectionContactUseCase {

    CollectionContactResponse registerCollectionContact(Long studentId, RegisterCollectionContactRequest request);
}
