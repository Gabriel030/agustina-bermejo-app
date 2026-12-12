package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.PreceptorCoverageFinder;
import com.red_escuela.backend.identity.api.PreceptorCoverageStudentCountPort;
import com.red_escuela.backend.identity.api.PreceptorCoverageTargetDescription;
import com.red_escuela.backend.identity.api.PreceptorCoverageTargetPort;
import com.red_escuela.backend.identity.domain.PreceptorCoverageStatus;
import com.red_escuela.backend.identity.dto.ListUncoveredPreceptorTargetsCommand;
import com.red_escuela.backend.identity.dto.PreviousPreceptorHolderResponse;
import com.red_escuela.backend.identity.dto.UncoveredPreceptorTargetResponse;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.events.OrphanedPreceptorAssignment;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditLatestOccurrence;
import com.red_escuela.backend.shared.audit.AuditLogRepository;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class UncoveredPreceptorTargetReader {

    private final PreceptorCoverageFinder preceptorCoverageFinder;
    private final PreceptorCoverageTargetPort preceptorCoverageTargetPort;
    private final PreceptorCoverageStudentCountPort studentCountPort;
    private final PersonRepository personRepository;
    private final AuditLogRepository auditLogRepository;

    public UncoveredPreceptorTargetReader(PreceptorCoverageFinder preceptorCoverageFinder,
                                          PreceptorCoverageTargetPort preceptorCoverageTargetPort,
                                          PreceptorCoverageStudentCountPort studentCountPort,
                                          PersonRepository personRepository,
                                          AuditLogRepository auditLogRepository) {
        this.preceptorCoverageFinder = preceptorCoverageFinder;
        this.preceptorCoverageTargetPort = preceptorCoverageTargetPort;
        this.studentCountPort = studentCountPort;
        this.personRepository = personRepository;
        this.auditLogRepository = auditLogRepository;
    }

    public PageResponse<UncoveredPreceptorTargetResponse> list(ListUncoveredPreceptorTargetsCommand command) {
        if (command.status() == PreceptorCoverageStatus.WITH_ACTIVE_REPLACEMENT) {
            return PageResponse.of(List.of(), command.page(), command.size());
        }
        Map<PreceptorTargetKind, Map<Long, List<OrphanedPreceptorAssignment>>> orphansByKind = groupOrphans(command.kind());
        Map<Long, String> holderNames = holderNames(orphansByKind);
        Map<Long, LocalDateTime> withdrawnAt = withdrawalDates(holderNames.keySet());
        List<UncoveredPreceptorTargetResponse> matching = orphansByKind.entrySet().stream()
                .flatMap(entry -> describeUncovered(entry.getKey(), entry.getValue(), holderNames, withdrawnAt).stream())
                .filter(target -> matchesSearch(target, command.search()))
                .sorted(Comparator.comparing(UncoveredPreceptorTargetResponse::kind)
                        .thenComparing(UncoveredPreceptorTargetResponse::name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(UncoveredPreceptorTargetResponse::targetId))
                .toList();
        return PageResponse.of(matching, command.page(), command.size());
    }

    private Map<PreceptorTargetKind, Map<Long, List<OrphanedPreceptorAssignment>>> groupOrphans(PreceptorTargetKind kindFilter) {
        Map<PreceptorTargetKind, Map<Long, List<OrphanedPreceptorAssignment>>> grouped = new LinkedHashMap<>();
        for (OrphanedPreceptorAssignment orphan : preceptorCoverageFinder.allOrphanedAssignments()) {
            if (kindFilter != null && orphan.kind() != kindFilter) {
                continue;
            }
            grouped.computeIfAbsent(orphan.kind(), kind -> new LinkedHashMap<>())
                    .computeIfAbsent(orphan.targetId(), id -> new ArrayList<>())
                    .add(orphan);
        }
        return grouped;
    }

    private Map<Long, String> holderNames(Map<PreceptorTargetKind, Map<Long, List<OrphanedPreceptorAssignment>>> orphansByKind) {
        Set<Long> personIds = orphansByKind.values().stream()
                .flatMap(byTarget -> byTarget.values().stream())
                .flatMap(List::stream)
                .map(OrphanedPreceptorAssignment::personId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (personIds.isEmpty()) {
            return Map.of();
        }
        return personRepository.findAllById(personIds).stream()
                .collect(Collectors.toMap(Person::getId, person -> person.getName() + " " + person.getLastname()));
    }

    private Map<Long, LocalDateTime> withdrawalDates(Set<Long> personIds) {
        if (personIds.isEmpty()) {
            return Map.of();
        }
        return auditLogRepository.findLatestOccurrences(AuditAction.STAFF_WITHDRAWN, AuditEntityType.PERSON, personIds).stream()
                .collect(Collectors.toMap(AuditLatestOccurrence::getEntityId, AuditLatestOccurrence::getOccurredAt));
    }

    private List<UncoveredPreceptorTargetResponse> describeUncovered(PreceptorTargetKind kind,
                                                                      Map<Long, List<OrphanedPreceptorAssignment>> orphansByTarget,
                                                                      Map<Long, String> holderNames,
                                                                      Map<Long, LocalDateTime> withdrawnAt) {
        Set<Long> uncoveredIds = preceptorCoverageFinder.targetIdsWithoutActivePreceptor(kind, orphansByTarget.keySet());
        if (uncoveredIds.isEmpty()) {
            return List.of();
        }
        Map<Long, PreceptorCoverageTargetDescription> descriptions = preceptorCoverageTargetPort.describe(kind, uncoveredIds);
        Map<Long, Integer> studentCounts = studentCountPort.countStudents(kind, uncoveredIds);
        return uncoveredIds.stream()
                .filter(descriptions::containsKey)
                .map(targetId -> new UncoveredPreceptorTargetResponse(kind, targetId,
                        descriptions.get(targetId).name(), descriptions.get(targetId).code(), descriptions.get(targetId).context(),
                        studentCounts.getOrDefault(targetId, 0),
                        PreceptorCoverageStatus.WITHOUT_ACTIVE_PRECEPTOR,
                        orphansByTarget.get(targetId).stream()
                                .map(orphan -> new PreviousPreceptorHolderResponse(orphan.personId(),
                                        holderNames.getOrDefault(orphan.personId(), ""),
                                        withdrawnAt.get(orphan.personId())))
                                .toList()))
                .toList();
    }

    private boolean matchesSearch(UncoveredPreceptorTargetResponse target, String search) {
        if (search == null || search.isBlank()) {
            return true;
        }
        String needle = normalize(search);
        String haystack = normalize(target.name() + " " + (target.context() == null ? "" : target.context()) + " "
                + target.previousHolders().stream().map(PreviousPreceptorHolderResponse::personName)
                .collect(Collectors.joining(" ")));
        return haystack.contains(needle);
    }

    private String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }
}
