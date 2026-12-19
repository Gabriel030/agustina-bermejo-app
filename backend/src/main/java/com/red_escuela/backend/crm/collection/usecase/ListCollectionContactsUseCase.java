package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionContactResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListCollectionContactsUseCase {

    PageResponse<CollectionContactResponse> listCollectionContacts(Long studentId, int page, int size);
}
