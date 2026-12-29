package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProspectDocumentationBucket;
import com.red_escuela.backend.enrollment.dto.ProspectFacetsResponse;
import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.dto.ProspectGridFilter;
import com.red_escuela.backend.enrollment.dto.ProspectLastContactBucket;
import com.red_escuela.backend.enrollment.dto.ProspectListItemResponse;
import com.red_escuela.backend.enrollment.dto.ProspectNextTaskBucket;
import com.red_escuela.backend.enrollment.dto.ProspectSort;
import com.red_escuela.backend.enrollment.entity.DocumentType;
import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.enrollment.entity.StudentDocument;
import com.red_escuela.backend.enrollment.repository.StudentDocumentRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProspectGridReader {

    public static final int DEFAULT_FACET_LIMIT = 50;
    public static final int MAX_FACET_LIMIT = 100;

    private final ProspectGridQuery gridRepository;
    private final ProspectFollowUpReader followUpReader;
    private final StudentDocumentRepository documentRepository;
    private final PersonNameFinder personNameFinder;
    private final Clock clock;

    public ProspectGridReader(ProspectGridQuery gridRepository, ProspectFollowUpReader followUpReader,
                              StudentDocumentRepository documentRepository, PersonNameFinder personNameFinder, Clock clock) {
        this.gridRepository = gridRepository;
        this.followUpReader = followUpReader;
        this.documentRepository = documentRepository;
        this.personNameFinder = personNameFinder;
        this.clock = clock;
    }

    public PageResponse<ProspectListItemResponse> list(ProspectGridFilter filter, ProspectSort sort, int page, int size) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        ProspectGridQuery.Page found = gridRepository.page(filter, sort, boundedPage, boundedSize,
                LocalDateTime.now(clock));
        List<Long> studentIds = found.rows().stream().map(ProspectGridQuery.Row::studentId).toList();
        Map<Long, Set<DocumentType>> uploaded = documentRepository.findByStudentIdIn(studentIds).stream()
                .collect(Collectors.groupingBy(document -> document.getStudent().getId(), Collectors.mapping(
                        StudentDocument::getType, Collectors.toCollection(() -> EnumSet.noneOf(DocumentType.class)))));
        Map<Long, ProspectFollowUpResponse> followUps = followUpReader.findByStudentIds(studentIds);
        List<ProspectListItemResponse> items = found.rows().stream().map(row -> toItem(row,
                uploaded.getOrDefault(row.studentId(), Set.of()), followUps.get(row.studentId()))).toList();
        return new PageResponse<>(items, boundedPage, boundedSize, found.total());
    }

    public ProspectFacetsResponse facets(ProspectGridFilter filter, String assigneeQuery, Integer limit) {
        int boundedLimit = limit == null ? DEFAULT_FACET_LIMIT : Math.min(Math.max(limit, 1), MAX_FACET_LIMIT);
        ProspectGridQuery.Facets facets = gridRepository.facets(filter, assigneeQuery, boundedLimit,
                LocalDateTime.now(clock));
        List<ProspectFacetsResponse.StageFacet> stage = Arrays.stream(ProspectStage.values())
                .map(value -> new ProspectFacetsResponse.StageFacet(value, facets.stage().getOrDefault(value, 0L))).toList();
        List<ProspectFacetsResponse.SourceFacet> source = new ArrayList<>(Arrays.stream(ProspectSource.values())
                .map(value -> new ProspectFacetsResponse.SourceFacet(value, facets.source().getOrDefault(value, 0L))).toList());
        source.add(new ProspectFacetsResponse.SourceFacet(null, facets.withoutSource()));
        List<ProspectFacetsResponse.LastContactFacet> lastContact = Arrays.stream(ProspectLastContactBucket.values())
                .map(value -> new ProspectFacetsResponse.LastContactFacet(value,
                        facets.lastContact().getOrDefault(value, 0L))).toList();
        List<ProspectFacetsResponse.NextTaskFacet> nextTask = Arrays.stream(ProspectNextTaskBucket.values())
                .map(value -> new ProspectFacetsResponse.NextTaskFacet(value,
                        facets.nextTask().getOrDefault(value, 0L))).toList();
        List<ProspectFacetsResponse.DocumentationFacet> documentation = Arrays.stream(ProspectDocumentationBucket.values())
                .map(value -> new ProspectFacetsResponse.DocumentationFacet(value,
                        facets.documentation().getOrDefault(value, 0L))).toList();
        return new ProspectFacetsResponse(facets.total(), stage, source, assignees(facets, assigneeQuery),
                facets.assigneeTruncated(), lastContact, nextTask, documentation);
    }

    private List<ProspectFacetsResponse.AssigneeFacet> assignees(ProspectGridQuery.Facets facets, String assigneeQuery) {
        Map<Long, String> names = personNameFinder.findFullNamesByPersonId(facets.assignee().stream()
                .map(ProspectGridQuery.AssigneeCount::personId).collect(Collectors.toCollection(HashSet::new)));
        List<ProspectFacetsResponse.AssigneeFacet> assignees = new ArrayList<>(facets.assignee().stream()
                .map(entry -> new ProspectFacetsResponse.AssigneeFacet(entry.personId(), names.get(entry.personId()),
                        entry.count()))
                .sorted(Comparator.comparingLong(ProspectFacetsResponse.AssigneeFacet::count).reversed()
                        .thenComparing(facet -> facet.label() == null ? "" : facet.label())).toList());
        if (assigneeQuery == null || assigneeQuery.isBlank()) {
            assignees.add(0, new ProspectFacetsResponse.AssigneeFacet(null, null, facets.unassigned()));
        }
        return assignees;
    }

    private static ProspectListItemResponse toItem(ProspectGridQuery.Row row, Set<DocumentType> uploaded,
                                                   ProspectFollowUpResponse followUp) {
        List<DocumentType> missing = Arrays.stream(DocumentType.values()).filter(type -> !uploaded.contains(type)).toList();
        return new ProspectListItemResponse(row.studentId(), row.personId(), row.firstName(), row.lastName(), row.email(),
                row.phoneNumber(), row.emailVerified(), row.registeredAt(), missing, followUp.stage(), followUp.source(),
                followUp.lossReason(), followUp.assignedPersonId(), followUp.assignedPersonName(), followUp.version(),
                row.lastContactAt(), row.nextTaskDueDate(), followUp.programId(), followUp.programCohortId());
    }
}
