package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.MyProspectTaskFilter;
import com.red_escuela.backend.enrollment.dto.MyTaskGridFilter;
import com.red_escuela.backend.enrollment.dto.MyTaskSort;
import com.red_escuela.backend.enrollment.dto.ProspectContactResponse;
import com.red_escuela.backend.enrollment.dto.ProspectTaskFacetsResponse;
import com.red_escuela.backend.enrollment.dto.ProspectTaskResponse;
import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonContactNote;
import com.red_escuela.backend.enrollment.entity.PersonFollowUpTask;
import com.red_escuela.backend.enrollment.repository.PersonContactNoteRepository;
import com.red_escuela.backend.enrollment.repository.PersonFollowUpTaskRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProspectCrmReader {

    private final ProspectAccess prospectAccess;
    private final PersonContactNoteRepository contactRepository;
    private final PersonFollowUpTaskRepository taskRepository;
    private final ProspectTaskGridQuery taskGridRepository;
    private final PersonNameFinder personNameFinder;
    private final StudentFinder studentFinder;
    private final CurrentPersonService currentPersonService;
    private final Clock clock;

    public ProspectCrmReader(ProspectAccess prospectAccess, PersonContactNoteRepository contactRepository,
                             PersonFollowUpTaskRepository taskRepository, ProspectTaskGridQuery taskGridRepository,
                             PersonNameFinder personNameFinder,
                             StudentFinder studentFinder, CurrentPersonService currentPersonService, Clock clock) {
        this.prospectAccess = prospectAccess;
        this.contactRepository = contactRepository;
        this.taskRepository = taskRepository;
        this.taskGridRepository = taskGridRepository;
        this.personNameFinder = personNameFinder;
        this.studentFinder = studentFinder;
        this.currentPersonService = currentPersonService;
        this.clock = clock;
    }

    public PageResponse<ProspectContactResponse> contacts(Long studentId, int page, int size) {
        Long personId = prospectAccess.requirePersonId(studentId);
        Pageable pageable = pageable(page, size);
        Page<PersonContactNote> found = contactRepository
                .findByPersonIdAndContextOrderByCreatedAtDescIdDesc(personId, FollowUpContext.ADMISSION, pageable);
        Map<Long, String> names = names(found.getContent().stream().map(PersonContactNote::getAuthorPersonId).toList());
        return pageOf(found, contact -> ProspectContactResponse.from(contact, authorName(contact, names)));
    }

    public PageResponse<ProspectTaskResponse> tasks(Long studentId, int page, int size) {
        Long personId = prospectAccess.requirePersonId(studentId);
        Page<PersonFollowUpTask> found = taskRepository.findByPersonIdAndContextOrderByStatusDescDueDateAscIdAsc(personId,
                FollowUpContext.ADMISSION, pageable(page, size));
        Map<Long, String> names = names(found.getContent().stream().map(PersonFollowUpTask::getAssigneePersonId).toList());
        LocalDate today = LocalDate.now(clock);
        return pageOf(found, task -> ProspectTaskResponse.from(task, studentId, null,
                names.get(task.getAssigneePersonId()), today));
    }

    public PageResponse<ProspectTaskResponse> myTasks(MyTaskGridFilter filter, MyTaskSort sort, int page, int size) {
        Long me = currentPersonService.resolveCurrentPerson().getId();
        LocalDate today = LocalDate.now(clock);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        ProspectTaskGridQuery.Page found = taskGridRepository.page(me, filter, sort, boundedPage, boundedSize, today);
        Map<Long, PersonFollowUpTask> byId = taskRepository.findAllById(found.taskIds()).stream()
                .collect(Collectors.toMap(PersonFollowUpTask::getId, Function.identity()));
        List<PersonFollowUpTask> tasks = found.taskIds().stream().map(byId::get).toList();
        List<Long> personIds = tasks.stream().map(PersonFollowUpTask::getPersonId).toList();
        Map<Long, Long> studentIds = studentFinder.findProspectIdsByPersonIds(personIds);
        Set<Long> nameIds = new HashSet<>(personIds);
        tasks.forEach(task -> nameIds.add(task.getAssigneePersonId()));
        Map<Long, String> names = names(nameIds);
        List<ProspectTaskResponse> items = tasks.stream().map(task -> ProspectTaskResponse.from(task,
                studentIds.get(task.getPersonId()), names.get(task.getPersonId()), names.get(task.getAssigneePersonId()),
                today)).toList();
        return new PageResponse<>(items, boundedPage, boundedSize, found.total());
    }

    public ProspectTaskFacetsResponse myTaskFacets(MyTaskGridFilter filter) {
        Long me = currentPersonService.resolveCurrentPerson().getId();
        LocalDate today = LocalDate.now(clock);
        Map<MyProspectTaskFilter, Long> counts = taskGridRepository.dueFacet(me, filter, today);
        List<ProspectTaskFacetsResponse.DueFacet> due = Arrays.stream(MyProspectTaskFilter.values())
                .map(value -> new ProspectTaskFacetsResponse.DueFacet(value, counts.getOrDefault(value, 0L))).toList();
        return new ProspectTaskFacetsResponse(taskGridRepository.total(me, filter, today), due);
    }

    public ProspectContactResponse toContactResponse(PersonContactNote contact) {
        return ProspectContactResponse.from(contact,
                authorName(contact, names(java.util.Collections.singletonList(contact.getAuthorPersonId()))));
    }

    public ProspectTaskResponse toTaskResponse(PersonFollowUpTask task, Long studentId) {
        Map<Long, String> names = names(List.of(task.getPersonId(), task.getAssigneePersonId()));
        return ProspectTaskResponse.from(task, studentId, names.get(task.getPersonId()),
                names.get(task.getAssigneePersonId()), LocalDate.now(clock));
    }

    private static String authorName(PersonContactNote contact, Map<Long, String> names) {
        return contact.getAuthorPersonId() == null ? null : names.get(contact.getAuthorPersonId());
    }

    private Map<Long, String> names(Collection<Long> personIds) {
        return personNameFinder.findFullNamesByPersonId(personIds.stream().filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet()));
    }

    private static Pageable pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), PageResponse.MAX_SIZE));
    }

    private static <S, T> PageResponse<T> pageOf(Page<S> found, Function<S, T> mapper) {
        return new PageResponse<>(found.getContent().stream().map(mapper).toList(), found.getNumber(), found.getSize(),
                found.getTotalElements());
    }
}
