package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionTaskResponse;
import com.red_escuela.backend.crm.collection.dto.CreateCollectionTaskRequest;

public interface CreateCollectionTaskUseCase {

    CollectionTaskResponse createCollectionTask(Long studentId, CreateCollectionTaskRequest request);
}
