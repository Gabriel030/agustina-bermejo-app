package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonContactNote;
import com.red_escuela.backend.enrollment.entity.PersonFollowUpTask;
import com.red_escuela.backend.enrollment.repository.PersonContactNoteRepository;
import com.red_escuela.backend.enrollment.repository.PersonFollowUpTaskRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class CollectionFollowUpReader {

    private final PersonContactNoteRepository contactRepository;
    private final PersonFollowUpTaskRepository taskRepository;

    public CollectionFollowUpReader(PersonContactNoteRepository contactRepository, PersonFollowUpTaskRepository taskRepository) {
        this.contactRepository = contactRepository;
        this.taskRepository = taskRepository;
    }

    public FollowUpPage<FollowUpContactView> contactsOf(Long personId, int page, int size) {
        Page<PersonContactNote> found = contactRepository.findByPersonIdAndContextOrderByCreatedAtDescIdDesc(personId,
                FollowUpContext.COLLECTION, PageRequest.of(page, size));
        return new FollowUpPage<>(found.getContent().stream().map(CollectionFollowUpReader::toView).toList(), found.getTotalElements());
    }

    public FollowUpPage<FollowUpTaskView> tasksOf(Long personId, int page, int size) {
        Page<PersonFollowUpTask> found = taskRepository.findByPersonIdAndContextOrderByStatusDescDueDateAscIdAsc(personId,
                FollowUpContext.COLLECTION, PageRequest.of(page, size));
        return new FollowUpPage<>(found.getContent().stream().map(CollectionFollowUpReader::toView).toList(), found.getTotalElements());
    }

    public Map<Long, LocalDateTime> lastContactAt(Collection<Long> personIds) {
        Map<Long, LocalDateTime> latest = new HashMap<>();
        if (personIds.isEmpty()) {
            return latest;
        }
        contactRepository.findLastContactTimes(personIds, FollowUpContext.COLLECTION)
                .forEach(row -> latest.put((Long) row[0], (LocalDateTime) row[1]));
        return latest;
    }

    public Map<Long, FollowUpTaskView> nextOpenTask(Collection<Long> personIds) {
        Map<Long, FollowUpTaskView> next = new HashMap<>();
        if (personIds.isEmpty()) {
            return next;
        }
        taskRepository.findOpenTasksOf(personIds, FollowUpContext.COLLECTION)
                .forEach(task -> next.putIfAbsent(task.getPersonId(), toView(task)));
        return next;
    }

    public Map<Long, FollowUpContactView> contactsByIds(Collection<Long> contactIds) {
        Map<Long, FollowUpContactView> byId = new HashMap<>();
        contactRepository.findAllById(contactIds).stream()
                .filter(contact -> contact.getContext() == FollowUpContext.COLLECTION)
                .forEach(contact -> byId.put(contact.getId(), toView(contact)));
        return byId;
    }

    public Map<Long, FollowUpTaskView> tasksByIds(Collection<Long> taskIds) {
        Map<Long, FollowUpTaskView> byId = new HashMap<>();
        List<PersonFollowUpTask> found = taskRepository.findAllById(taskIds);
        found.forEach(task -> byId.put(task.getId(), toView(task)));
        return byId;
    }

    static FollowUpContactView toView(PersonContactNote contact) {
        return new FollowUpContactView(contact.getId(), contact.getPersonId(), FollowUpContactKind.valueOf(contact.getType().name()),
                contact.getNote(), contact.getAuthorPersonId(), contact.getCreatedAt());
    }

    static FollowUpTaskView toView(PersonFollowUpTask task) {
        return new FollowUpTaskView(task.getId(), task.getPersonId(), task.getDescription(), task.getDueDate(),
                task.getAssigneePersonId(), task.isDone(), task.getCreatedAt());
    }
}
