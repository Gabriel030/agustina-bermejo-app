package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionTaskResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListCollectionTasksUseCase {

    PageResponse<CollectionTaskResponse> listCollectionTasks(Long studentId, int page, int size);
}
