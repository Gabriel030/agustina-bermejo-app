package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionTaskResponse;
import com.red_escuela.backend.crm.collection.specialist.CollectionCaseReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListCollectionTasksService implements ListCollectionTasksUseCase {

    private final CollectionCaseReader reader;

    public ListCollectionTasksService(CollectionCaseReader reader) {
        this.reader = reader;
    }

    @Override
    public PageResponse<CollectionTaskResponse> listCollectionTasks(Long studentId, int page, int size) {
        return reader.tasks(studentId, page, size);
    }
}
