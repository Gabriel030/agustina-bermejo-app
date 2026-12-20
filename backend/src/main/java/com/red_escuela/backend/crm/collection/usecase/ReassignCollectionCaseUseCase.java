package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionCaseResponse;

public interface ReassignCollectionCaseUseCase {

    CollectionCaseResponse reassignCollectionCase(Long studentId, Long assigneePersonId, long version);
}
