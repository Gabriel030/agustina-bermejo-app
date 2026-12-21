package com.red_escuela.backend.crm.collection.usecase;

import com.red_escuela.backend.crm.collection.dto.CollectionTaskResponse;
import com.red_escuela.backend.crm.collection.specialist.CollectionCaseReader;
import com.red_escuela.backend.crm.collection.specialist.CollectionTaskManager;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CompleteCollectionTaskService implements CompleteCollectionTaskUseCase {

    private final CollectionTaskManager manager;
    private final CollectionCaseReader reader;

    public CompleteCollectionTaskService(CollectionTaskManager manager, CollectionCaseReader reader) {
        this.manager = manager;
        this.reader = reader;
    }

    @Override
    public CollectionTaskResponse completeCollectionTask(Long studentId, Long taskId) {
        return reader.task(manager.complete(studentId, taskId).id());
    }
}
