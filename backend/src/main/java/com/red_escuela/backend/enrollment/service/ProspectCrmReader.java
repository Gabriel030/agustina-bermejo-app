package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.MyProspectTaskFilter;
import com.red_escuela.backend.enrollment.dto.ProspectContactResponse;
import com.red_escuela.backend.enrollment.dto.ProspectTaskResponse;
import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonContactNote;
import com.red_escuela.backend.enrollment.entity.PersonFollowUpTask;
import com.red_escuela.backend.enrollment.repository.PersonContactNoteRepository;
import com.red_escuela.backend.enrollment.repository.PersonFollowUpTaskRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

@Service
@Transactional(readOnly = true)
public class ProspectCrmReader {

    private static final LocalDate EARLIEST = LocalDate.of(1900, 1, 1);
    private static final LocalDate LATEST = LocalDate.of(9999, 12, 31);

    private final ProspectAccess prospectAccess;
    private final PersonContactNoteRepository contactRepository;
    private final PersonFollowUpTaskRepository taskRepository;
    private final PersonNameFinder personNameFinder;
    private final StudentFinder studentFinder;
    private final CurrentPersonService currentPersonService;
    private final Clock clock;

    public ProspectCrmReader(ProspectAccess prospectAccess, PersonContactNoteRepository contactRepository,
                             PersonFollowUpTaskRepository taskRepository, PersonNameFinder personNameFinder,
                             StudentFinder studentFinder, CurrentPersonService currentPersonService, Clock clock) {
        this.prospectAccess = prospectAccess;
        this.contactRepository = contactRepository;
        this.taskRepository = taskRepository;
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

    public PageResponse<ProspectTaskResponse> myTasks(MyProspectTaskFilter filter, int page, int size) {
        Long me = currentPersonService.resolveCurrentPerson().getId();
        LocalDate today = LocalDate.now(clock);
        Page<PersonFollowUpTask> found = taskRepository.findOpenOfAssignee(FollowUpContext.ADMISSION, me, lowerBound(filter, today),
                upperBound(filter, today), StudentOnboardingStatus.PROSPECTO, pageable(page, size));
        List<Long> personIds = found.getContent().stream().map(PersonFollowUpTask::getPersonId).toList();
        Map<Long, Long> studentIds = studentFinder.findProspectIdsByPersonIds(personIds);
        Set<Long> nameIds = new HashSet<>(personIds);
        found.getContent().forEach(task -> nameIds.add(task.getAssigneePersonId()));
        Map<Long, String> names = names(nameIds);
        return pageOf(found, task -> ProspectTaskResponse.from(task, studentIds.get(task.getPersonId()),
                names.get(task.getPersonId()), names.get(task.getAssigneePersonId()), today));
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

    private static LocalDate lowerBound(MyProspectTaskFilter filter, LocalDate today) {
        if (filter == null || filter == MyProspectTaskFilter.OVERDUE) {
            return EARLIEST;
        }
        return filter == MyProspectTaskFilter.TODAY ? today : today.plusDays(1);
    }

    private static LocalDate upperBound(MyProspectTaskFilter filter, LocalDate today) {
        if (filter == null || filter == MyProspectTaskFilter.UPCOMING) {
            return LATEST;
        }
        return filter == MyProspectTaskFilter.TODAY ? today : today.minusDays(1);
    }

    private static Pageable pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), PageResponse.MAX_SIZE));
    }

    private static <S, T> PageResponse<T> pageOf(Page<S> found, Function<S, T> mapper) {
        return new PageResponse<>(found.getContent().stream().map(mapper).toList(), found.getNumber(), found.getSize(),
                found.getTotalElements());
    }
}
