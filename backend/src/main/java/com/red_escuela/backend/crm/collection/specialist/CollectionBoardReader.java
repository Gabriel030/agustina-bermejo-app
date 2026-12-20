package com.red_escuela.backend.crm.collection.specialist;

import com.red_escuela.backend.billing.api.OverdueContactEntry;
import com.red_escuela.backend.billing.api.OverdueContactRoster;
import com.red_escuela.backend.crm.collection.domain.CollectionCaseFilter;
import com.red_escuela.backend.crm.collection.domain.CollectionCaseRow;
import com.red_escuela.backend.crm.collection.domain.CollectionCaseSort;
import com.red_escuela.backend.crm.collection.domain.CollectionColumn;
import com.red_escuela.backend.crm.collection.domain.CollectionPromiseState;
import com.red_escuela.backend.crm.collection.domain.LastContactBucket;
import com.red_escuela.backend.crm.collection.domain.NextTaskBucket;
import com.red_escuela.backend.crm.collection.dto.CollectionCaseFacetsResponse;
import com.red_escuela.backend.crm.collection.dto.CollectionCaseRowResponse;
import com.red_escuela.backend.crm.collection.entity.CollectionCase;
import com.red_escuela.backend.crm.collection.entity.PaymentPromise;
import com.red_escuela.backend.crm.collection.repository.CollectionCaseRepository;
import com.red_escuela.backend.crm.collection.repository.PaymentPromiseRepository;
import com.red_escuela.backend.enrollment.api.CollectionFollowUpReader;
import com.red_escuela.backend.enrollment.api.FollowUpTaskView;
import com.red_escuela.backend.identity.api.PersonIdentityFinder;
import com.red_escuela.backend.identity.api.PersonIdentityView;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class CollectionBoardReader {

    private final OverdueContactRoster roster;
    private final PersonIdentityFinder identityFinder;
    private final PersonNameFinder nameFinder;
    private final CollectionCaseRepository caseRepository;
    private final PaymentPromiseRepository promiseRepository;
    private final PaymentPromiseStatusResolver statusResolver;
    private final CollectionFollowUpReader followUpReader;
    private final Clock clock;

    public CollectionBoardReader(OverdueContactRoster roster, PersonIdentityFinder identityFinder, PersonNameFinder nameFinder,
                                 CollectionCaseRepository caseRepository, PaymentPromiseRepository promiseRepository,
                                 PaymentPromiseStatusResolver statusResolver, CollectionFollowUpReader followUpReader, Clock clock) {
        this.roster = roster;
        this.identityFinder = identityFinder;
        this.nameFinder = nameFinder;
        this.caseRepository = caseRepository;
        this.promiseRepository = promiseRepository;
        this.statusResolver = statusResolver;
        this.followUpReader = followUpReader;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<CollectionCaseRowResponse> page(CollectionCaseFilter filter, CollectionCaseSort sort, int page, int size) {
        LocalDate today = LocalDate.now(clock);
        List<CollectionCaseRowResponse> matching = rows().stream().filter(row -> filter.accepts(row, today, null))
                .sorted(sort.comparator(today)).map(CollectionCaseRowResponse::from).toList();
        return PageResponse.of(matching, page, size);
    }

    @Transactional(readOnly = true)
    public CollectionCaseFacetsResponse facets(CollectionCaseFilter filter) {
        LocalDate today = LocalDate.now(clock);
        List<CollectionCaseRow> all = rows();
        long total = all.stream().filter(row -> filter.accepts(row, today, null)).count();
        List<CollectionCaseRow> forPromise = all.stream().filter(row -> filter.accepts(row, today, CollectionColumn.PROMISE)).toList();
        List<CollectionCaseRow> forAssignee = all.stream().filter(row -> filter.accepts(row, today, CollectionColumn.ASSIGNEE)).toList();
        List<CollectionCaseRow> forLastContact = all.stream().filter(row -> filter.accepts(row, today, CollectionColumn.LAST_CONTACT)).toList();
        List<CollectionCaseRow> forNextTask = all.stream().filter(row -> filter.accepts(row, today, CollectionColumn.NEXT_TASK)).toList();
        Map<CollectionPromiseState, Long> promises = counts(forPromise, CollectionCaseRow::promiseState, CollectionPromiseState.class);
        Map<LastContactBucket, Long> lastContact = counts(forLastContact, row -> row.lastContactBucket(today), LastContactBucket.class);
        Map<NextTaskBucket, Long> nextTask = counts(forNextTask, row -> row.nextTaskBucket(today), NextTaskBucket.class);
        return new CollectionCaseFacetsResponse(total,
                promises.entrySet().stream().map(entry -> new CollectionCaseFacetsResponse.CollectionPromiseFacet(entry.getKey(), entry.getValue())).toList(),
                assigneeFacets(forAssignee),
                lastContact.entrySet().stream().map(entry -> new CollectionCaseFacetsResponse.CollectionLastContactFacet(entry.getKey(), entry.getValue())).toList(),
                nextTask.entrySet().stream().map(entry -> new CollectionCaseFacetsResponse.CollectionNextTaskFacet(entry.getKey(), entry.getValue())).toList());
    }

    private static List<CollectionCaseFacetsResponse.CollectionAssigneeFacet> assigneeFacets(List<CollectionCaseRow> rows) {
        Map<Long, CollectionCaseFacetsResponse.CollectionAssigneeFacet> named = new LinkedHashMap<>();
        long unassigned = 0;
        for (CollectionCaseRow row : rows) {
            if (row.assigneePersonId() == null) {
                unassigned++;
            } else {
                named.merge(row.assigneePersonId(), new CollectionCaseFacetsResponse.CollectionAssigneeFacet(row.assigneePersonId(),
                                row.assigneeName(), 1),
                        (left, right) -> new CollectionCaseFacetsResponse.CollectionAssigneeFacet(left.personId(), left.name(), left.count() + 1));
            }
        }
        List<CollectionCaseFacetsResponse.CollectionAssigneeFacet> facets = new ArrayList<>(named.values().stream()
                .sorted(Comparator.comparing(facet -> facet.name() == null ? "" : facet.name().toLowerCase())).toList());
        facets.add(new CollectionCaseFacetsResponse.CollectionAssigneeFacet(null, "Sin asignar", unassigned));
        return facets;
    }

    private static <E extends Enum<E>> Map<E, Long> counts(List<CollectionCaseRow> rows, Function<CollectionCaseRow, E> classifier,
                                                           Class<E> type) {
        Map<E, Long> counts = new EnumMap<>(type);
        for (E value : type.getEnumConstants()) {
            counts.put(value, 0L);
        }
        rows.forEach(row -> counts.merge(classifier.apply(row), 1L, Long::sum));
        return counts;
    }

    List<CollectionCaseRow> rows() {
        List<OverdueContactEntry> contacts = roster.overdueContacts();
        List<Long> studentIds = contacts.stream().map(OverdueContactEntry::studentId).toList();
        Map<Long, PersonIdentityView> identities = identityFinder.findByStudentIds(studentIds);
        Map<Long, CollectionCase> cases = caseRepository.findByStudentIdIn(studentIds).stream()
                .collect(Collectors.toMap(CollectionCase::getStudentId, Function.identity()));
        Map<Long, String> assigneeNames = nameFinder.findFullNamesByPersonId(cases.values().stream()
                .map(CollectionCase::getAssigneePersonId).filter(Objects::nonNull).collect(Collectors.toSet()));
        List<Long> personIds = identities.values().stream().map(PersonIdentityView::personId).toList();
        Map<Long, LocalDateTime> lastContacts = followUpReader.lastContactAt(personIds);
        Map<Long, FollowUpTaskView> nextTasks = followUpReader.nextOpenTask(personIds);
        Map<Long, CollectionPromiseState> promiseStates = latestPromiseStates(cases);
        List<CollectionCaseRow> rows = new ArrayList<>();
        for (OverdueContactEntry contact : contacts) {
            PersonIdentityView identity = identities.get(contact.studentId());
            if (identity == null) {
                continue;
            }
            CollectionCase collectionCase = cases.get(contact.studentId());
            Long assigneeId = collectionCase == null ? null : collectionCase.getAssigneePersonId();
            LocalDateTime lastContact = lastContacts.get(identity.personId());
            FollowUpTaskView nextTask = nextTasks.get(identity.personId());
            rows.add(new CollectionCaseRow(contact.studentId(), identity.lastname() + ", " + identity.name(), identity.dni(),
                    contact.oldestDaysOverdue(), contact.overdueInstallments(),
                    promiseStates.getOrDefault(contact.studentId(), CollectionPromiseState.NONE), assigneeId,
                    assigneeId == null ? null : assigneeNames.get(assigneeId), lastContact == null ? null : lastContact.toLocalDate(),
                    nextTask == null ? null : nextTask.dueDate(), nextTask == null ? null : nextTask.description()));
        }
        return rows;
    }

    private Map<Long, CollectionPromiseState> latestPromiseStates(Map<Long, CollectionCase> casesByStudent) {
        Map<Long, Long> studentByCase = new HashMap<>();
        casesByStudent.forEach((studentId, collectionCase) -> studentByCase.put(collectionCase.getId(), studentId));
        Map<Long, PaymentPromise> latest = new LinkedHashMap<>();
        promiseRepository.findByCollectionCaseIdInOrderByRegisteredAtDescIdDesc(studentByCase.keySet())
                .forEach(promise -> latest.putIfAbsent(promise.getCollectionCaseId(), promise));
        Map<Long, CollectionPromiseState> states = new HashMap<>();
        latest.forEach((caseId, promise) -> {
            Long studentId = studentByCase.get(caseId);
            states.put(studentId, CollectionPromiseState.of(statusResolver.resolve(promise, studentId)));
        });
        return states;
    }
}
