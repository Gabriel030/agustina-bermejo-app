package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.ContactType;
import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonContactNote;
import com.red_escuela.backend.enrollment.entity.PersonFollowUpTask;
import com.red_escuela.backend.enrollment.repository.PersonContactNoteRepository;
import com.red_escuela.backend.enrollment.repository.PersonFollowUpTaskRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class CollectionFollowUpWriter {

    private final PersonContactNoteRepository contactRepository;
    private final PersonFollowUpTaskRepository taskRepository;

    public CollectionFollowUpWriter(PersonContactNoteRepository contactRepository, PersonFollowUpTaskRepository taskRepository) {
        this.contactRepository = contactRepository;
        this.taskRepository = taskRepository;
    }

    @Transactional
    public FollowUpContactView registerContact(Long personId, FollowUpContactKind type, String note, Long authorPersonId,
                                               LocalDateTime now) {
        PersonContactNote saved = contactRepository.saveAndFlush(PersonContactNote.register(personId,
                FollowUpContext.COLLECTION, ContactType.valueOf(type.name()), note, authorPersonId, now));
        return CollectionFollowUpReader.toView(saved);
    }

    @Transactional
    public FollowUpTaskView createTask(Long personId, String description, LocalDate dueDate, Long assigneePersonId,
                                       Long createdByPersonId, LocalDateTime now) {
        PersonFollowUpTask saved = taskRepository.saveAndFlush(PersonFollowUpTask.create(personId, FollowUpContext.COLLECTION,
                description, dueDate, assigneePersonId, createdByPersonId, now));
        return CollectionFollowUpReader.toView(saved);
    }

    @Transactional
    public FollowUpTaskView completeTask(Long taskId, Long personId, Long completedByPersonId, LocalDateTime now) {
        PersonFollowUpTask task = taskRepository.findByIdForUpdate(taskId)
                .filter(found -> found.getContext() == FollowUpContext.COLLECTION && found.getPersonId().equals(personId))
                .orElseThrow(() -> new CollectionTaskNotFoundException(taskId));
        if (!task.isDone()) {
            task.complete(completedByPersonId, now);
        }
        return CollectionFollowUpReader.toView(taskRepository.saveAndFlush(task));
    }
}
