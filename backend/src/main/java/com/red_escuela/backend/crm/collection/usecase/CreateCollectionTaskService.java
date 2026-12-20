package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionTaskResponse;
import com.red_escuela.backend.crm.collection.dto.CreateCollectionTaskRequest;
import com.red_escuela.backend.crm.collection.specialist.CollectionCaseReader;
import com.red_escuela.backend.crm.collection.specialist.CollectionTaskManager;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateCollectionTaskService implements CreateCollectionTaskUseCase {

    private final CollectionTaskManager manager;
    private final CollectionCaseReader reader;

    public CreateCollectionTaskService(CollectionTaskManager manager, CollectionCaseReader reader) {
        this.manager = manager;
        this.reader = reader;
    }

    @Override
    public CollectionTaskResponse createCollectionTask(Long studentId, CreateCollectionTaskRequest request) {
        return reader.task(manager.create(studentId, request).id());
    }
}
