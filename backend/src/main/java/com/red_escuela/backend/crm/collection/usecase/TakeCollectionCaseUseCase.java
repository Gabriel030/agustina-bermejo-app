package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionCaseResponse;

public interface TakeCollectionCaseUseCase {

    CollectionCaseResponse takeCollectionCase(Long studentId);
}
