package com.red_escuela.backend.crm.collection.specialist;

import com.red_escuela.backend.billing.api.OverdueContactEntry;
import com.red_escuela.backend.billing.api.OverdueContactRoster;
import com.red_escuela.backend.crm.collection.domain.CollectionPromiseState;
import com.red_escuela.backend.crm.collection.domain.PaymentPromiseStatus;
import com.red_escuela.backend.crm.collection.dto.CollectionCaseResponse;
import com.red_escuela.backend.crm.collection.dto.CollectionContactResponse;
import com.red_escuela.backend.crm.collection.dto.CollectionTaskResponse;
import com.red_escuela.backend.crm.collection.dto.PaymentPromiseResponse;
import com.red_escuela.backend.crm.collection.entity.CollectionCase;
import com.red_escuela.backend.crm.collection.entity.PaymentPromise;
import com.red_escuela.backend.crm.collection.repository.CollectionCaseRepository;
import com.red_escuela.backend.crm.collection.repository.PaymentPromiseRepository;
import com.red_escuela.backend.enrollment.api.CollectionFollowUpReader;
import com.red_escuela.backend.enrollment.api.CollectionTaskNotFoundException;
import com.red_escuela.backend.enrollment.api.FollowUpContactView;
import com.red_escuela.backend.enrollment.api.FollowUpPage;
import com.red_escuela.backend.enrollment.api.FollowUpTaskView;
import com.red_escuela.backend.identity.api.PersonIdentityFinder;
import com.red_escuela.backend.identity.api.PersonIdentityView;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class CollectionCaseReader {

    private final StudentFinder studentFinder;
    private final PersonIdentityFinder identityFinder;
    private final PersonNameFinder nameFinder;
    private final OverdueContactRoster roster;
    private final CollectionCaseRepository caseRepository;
    private final PaymentPromiseRepository promiseRepository;
    private final PaymentPromiseStatusResolver statusResolver;
    private final CollectionFollowUpReader followUpReader;
    private final Clock clock;

    public CollectionCaseReader(StudentFinder studentFinder, PersonIdentityFinder identityFinder, PersonNameFinder nameFinder,
                                OverdueContactRoster roster, CollectionCaseRepository caseRepository,
                                PaymentPromiseRepository promiseRepository, PaymentPromiseStatusResolver statusResolver,
                                CollectionFollowUpReader followUpReader, Clock clock) {
        this.studentFinder = studentFinder;
        this.identityFinder = identityFinder;
        this.nameFinder = nameFinder;
        this.roster = roster;
        this.caseRepository = caseRepository;
        this.promiseRepository = promiseRepository;
        this.statusResolver = statusResolver;
        this.followUpReader = followUpReader;
        this.clock = clock;
    }

    public CollectionCaseResponse detail(Long studentId) {
        studentFinder.requirePersonIdByStudentId(studentId);
        PersonIdentityView identity = identityFinder.findByStudentIds(List.of(studentId)).get(studentId);
        Optional<CollectionCase> found = caseRepository.findByStudentId(studentId);
        Optional<OverdueContactEntry> overdue = roster.overdueContacts().stream()
                .filter(entry -> entry.studentId().equals(studentId)).findFirst();
        Long assigneeId = found.map(CollectionCase::getAssigneePersonId).orElse(null);
        String assigneeName = assigneeId == null ? null : nameFinder.findFullNamesByPersonId(List.of(assigneeId)).get(assigneeId);
        CollectionPromiseState promiseState = found.flatMap(this::latestPromise)
                .map(promise -> CollectionPromiseState.of(statusResolver.resolve(promise, studentId)))
                .orElse(CollectionPromiseState.NONE);
        return new CollectionCaseResponse(studentId, identity.lastname() + ", " + identity.name(), identity.dni(),
                overdue.map(OverdueContactEntry::oldestDaysOverdue).orElse(null),
                overdue.map(OverdueContactEntry::overdueInstallments).orElse(null), overdue.isPresent(), promiseState, assigneeId,
                assigneeName, found.map(CollectionCase::getVersion).orElse(0L));
    }

    public PageResponse<CollectionContactResponse> contacts(Long studentId, int page, int size) {
        Long personId = studentFinder.requirePersonIdByStudentId(studentId);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        FollowUpPage<FollowUpContactView> found = followUpReader.contactsOf(personId, boundedPage, boundedSize);
        return new PageResponse<>(contactResponses(studentId, found.items()), boundedPage, boundedSize, found.total());
    }

    public CollectionContactResponse contact(Long studentId, Long contactId) {
        Map<Long, FollowUpContactView> found = followUpReader.contactsByIds(List.of(contactId));
        return contactResponses(studentId, List.of(found.get(contactId))).getFirst();
    }

    public PageResponse<PaymentPromiseResponse> promises(Long studentId, int page, int size) {
        studentFinder.requirePersonIdByStudentId(studentId);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        Optional<CollectionCase> found = caseRepository.findByStudentId(studentId);
        if (found.isEmpty()) {
            return new PageResponse<>(List.of(), boundedPage, boundedSize, 0);
        }
        org.springframework.data.domain.Page<PaymentPromise> promises = promiseRepository
                .findByCollectionCaseIdOrderByRegisteredAtDescIdDesc(found.get().getId(), PageRequest.of(boundedPage, boundedSize));
        Map<Long, String> names = nameFinder.findFullNamesByPersonId(promises.getContent().stream()
                .map(PaymentPromise::getRegisteredByPersonId).collect(java.util.stream.Collectors.toSet()));
        return new PageResponse<>(promises.getContent().stream().map(promise -> promiseResponse(promise, studentId, names)).toList(),
                boundedPage, boundedSize, promises.getTotalElements());
    }

    public PageResponse<CollectionTaskResponse> tasks(Long studentId, int page, int size) {
        Long personId = studentFinder.requirePersonIdByStudentId(studentId);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        FollowUpPage<FollowUpTaskView> found = followUpReader.tasksOf(personId, boundedPage, boundedSize);
        return new PageResponse<>(taskResponses(found.items()), boundedPage, boundedSize, found.total());
    }

    public CollectionTaskResponse task(Long taskId) {
        FollowUpTaskView found = followUpReader.tasksByIds(List.of(taskId)).get(taskId);
        if (found == null) {
            throw new CollectionTaskNotFoundException(taskId);
        }
        return taskResponses(List.of(found)).getFirst();
    }

    private List<CollectionContactResponse> contactResponses(Long studentId, List<FollowUpContactView> contacts) {
        Set<Long> personIds = new HashSet<>();
        contacts.forEach(contact -> {
            if (contact.authorPersonId() != null) {
                personIds.add(contact.authorPersonId());
            }
        });
        Map<Long, PaymentPromise> promisesByContact = new HashMap<>();
        promiseRepository.findByContactNoteIdIn(contacts.stream().map(FollowUpContactView::id).toList())
                .forEach(promise -> {
                    promisesByContact.put(promise.getContactNoteId(), promise);
                    personIds.add(promise.getRegisteredByPersonId());
                });
        Map<Long, String> names = nameFinder.findFullNamesByPersonId(personIds);
        List<CollectionContactResponse> responses = new ArrayList<>();
        for (FollowUpContactView contact : contacts) {
            PaymentPromise promise = promisesByContact.get(contact.id());
            responses.add(new CollectionContactResponse(contact.id(), contact.type(), contact.note(),
                    contact.authorPersonId() == null ? null : names.get(contact.authorPersonId()), contact.createdAt(),
                    promise == null ? null : promiseResponse(promise, studentId, names)));
        }
        return responses;
    }

    private PaymentPromiseResponse promiseResponse(PaymentPromise promise, Long studentId, Map<Long, String> names) {
        PaymentPromiseStatus status = statusResolver.resolve(promise, studentId);
        return new PaymentPromiseResponse(promise.getId(), promise.getPromisedDate(), promise.promisedMoney(), status,
                promise.getRegisteredAt(), names.get(promise.getRegisteredByPersonId()));
    }

    private List<CollectionTaskResponse> taskResponses(List<FollowUpTaskView> tasks) {
        Map<Long, String> names = nameFinder.findFullNamesByPersonId(tasks.stream().map(FollowUpTaskView::assigneePersonId)
                .collect(java.util.stream.Collectors.toSet()));
        LocalDate today = LocalDate.now(clock);
        return tasks.stream().map(task -> new CollectionTaskResponse(task.id(), task.description(), task.dueDate(),
                task.assigneePersonId(), names.get(task.assigneePersonId()),
                task.done() ? CollectionTaskResponse.TaskStatus.DONE : CollectionTaskResponse.TaskStatus.OPEN,
                task.overdueOn(today))).toList();
    }

    private Optional<PaymentPromise> latestPromise(CollectionCase collectionCase) {
        return promiseRepository.findByCollectionCaseIdOrderByRegisteredAtDescIdDesc(collectionCase.getId(), PageRequest.of(0, 1))
                .getContent().stream().findFirst();
    }
}
