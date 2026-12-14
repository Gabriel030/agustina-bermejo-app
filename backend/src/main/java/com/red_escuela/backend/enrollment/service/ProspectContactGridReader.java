package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProspectContactFacetsResponse;
import com.red_escuela.backend.enrollment.dto.ProspectContactGridFilter;
import com.red_escuela.backend.enrollment.dto.ProspectContactListItemResponse;
import com.red_escuela.backend.enrollment.dto.ProspectContactSort;
import com.red_escuela.backend.enrollment.entity.ContactType;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProspectContactGridReader {

    public static final int DEFAULT_FACET_LIMIT = 50;
    public static final int MAX_FACET_LIMIT = 100;

    private final ProspectContactGridQuery gridQuery;
    private final PersonNameFinder personNameFinder;

    public ProspectContactGridReader(ProspectContactGridQuery gridQuery, PersonNameFinder personNameFinder) {
        this.gridQuery = gridQuery;
        this.personNameFinder = personNameFinder;
    }

    public PageResponse<ProspectContactListItemResponse> list(ProspectContactGridFilter filter, ProspectContactSort sort,
                                                              int page, int size) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        ProspectContactGridQuery.Page found = gridQuery.page(filter, sort, boundedPage, boundedSize);
        Set<Long> personIds = new HashSet<>();
        found.rows().forEach(row -> {
            personIds.add(row.personId());
            if (row.authorPersonId() != null) {
                personIds.add(row.authorPersonId());
            }
        });
        Map<Long, String> names = personNameFinder.findFullNamesByPersonId(personIds);
        List<ProspectContactListItemResponse> items = found.rows().stream().map(row -> new ProspectContactListItemResponse(
                row.id(), row.studentId(), names.get(row.personId()), row.type(), row.note(), row.authorPersonId(),
                row.authorPersonId() == null ? null : names.get(row.authorPersonId()), row.createdAt())).toList();
        return new PageResponse<>(items, boundedPage, boundedSize, found.total());
    }

    public ProspectContactFacetsResponse facets(ProspectContactGridFilter filter, String authorQuery, Integer limit) {
        int boundedLimit = limit == null ? DEFAULT_FACET_LIMIT : Math.min(Math.max(limit, 1), MAX_FACET_LIMIT);
        ProspectContactGridQuery.Facets facets = gridQuery.facets(filter, authorQuery, boundedLimit);
        List<ProspectContactFacetsResponse.ContactTypeFacet> type = Arrays.stream(ContactType.values())
                .map(value -> new ProspectContactFacetsResponse.ContactTypeFacet(value, facets.type().getOrDefault(value, 0L)))
                .toList();
        return new ProspectContactFacetsResponse(facets.total(), type, authors(facets, authorQuery),
                facets.authorTruncated());
    }

    private List<ProspectContactFacetsResponse.ContactAuthorFacet> authors(ProspectContactGridQuery.Facets facets,
                                                                    String authorQuery) {
        Map<Long, String> names = personNameFinder.findFullNamesByPersonId(facets.author().stream()
                .map(ProspectContactGridQuery.AuthorCount::personId).filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new)));
        List<ProspectContactFacetsResponse.ContactAuthorFacet> authors = new ArrayList<>(facets.author().stream()
                .map(entry -> new ProspectContactFacetsResponse.ContactAuthorFacet(entry.personId(), names.get(entry.personId()),
                        entry.count()))
                .sorted(Comparator.comparingLong(ProspectContactFacetsResponse.ContactAuthorFacet::count).reversed()
                        .thenComparing(facet -> facet.label() == null ? "" : facet.label())).toList());
        if (authorQuery == null || authorQuery.isBlank()) {
            authors.add(0, new ProspectContactFacetsResponse.ContactAuthorFacet(null, null, facets.system()));
        }
        return authors;
    }
}
