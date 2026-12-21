package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionTaskResponse;

public interface CompleteCollectionTaskUseCase {

    CollectionTaskResponse completeCollectionTask(Long studentId, Long taskId);
}
