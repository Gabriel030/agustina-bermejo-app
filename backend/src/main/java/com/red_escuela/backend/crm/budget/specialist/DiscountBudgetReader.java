package com.red_escuela.backend.crm.budget.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryFilter;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntrySort;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetFilter;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetSort;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetTotals;
import com.red_escuela.backend.crm.budget.dto.DiscountBudgetEntryFacetsResponse;
import com.red_escuela.backend.crm.budget.dto.DiscountBudgetEntryResponse;
import com.red_escuela.backend.crm.budget.dto.DiscountBudgetFacetsResponse;
import com.red_escuela.backend.crm.budget.dto.DiscountBudgetResponse;
import com.red_escuela.backend.crm.budget.entity.DiscountBudget;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetNotFoundException;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetEntryGridQuery;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetGridQuery;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetRepository;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetTotalsQuery;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Component
@Transactional(readOnly = true)
public class DiscountBudgetReader {

    private final DiscountBudgetRepository budgetRepository;
    private final DiscountBudgetTotalsQuery totalsQuery;
    private final DiscountBudgetGridQuery gridQuery;
    private final DiscountBudgetEntryGridQuery entryGridQuery;
    private final PersonNameFinder personNameFinder;

    public DiscountBudgetReader(DiscountBudgetRepository budgetRepository, DiscountBudgetTotalsQuery totalsQuery,
                                DiscountBudgetGridQuery gridQuery, DiscountBudgetEntryGridQuery entryGridQuery,
                                PersonNameFinder personNameFinder) {
        this.budgetRepository = budgetRepository;
        this.totalsQuery = totalsQuery;
        this.gridQuery = gridQuery;
        this.entryGridQuery = entryGridQuery;
        this.personNameFinder = personNameFinder;
    }

    public DiscountBudgetResponse get(Long budgetId) {
        DiscountBudget budget = requireBudget(budgetId);
        DiscountBudgetTotals totals = totalsQuery.forBudget(budgetId, budget.getLimit());
        Map<Long, String> names = personNameFinder.findFullNamesByPersonId(List.of(budget.getCreatedByPersonId()));
        return DiscountBudgetResponse.of(budget.getId(), budget.getCategory(), budget.getPeriodYear(),
                budget.getPeriodQuarter(), budget.getPeriodStart(), budget.getPeriodEnd(), totals, budget.getVersion(),
                budget.getCreatedByPersonId(), names.get(budget.getCreatedByPersonId()), budget.getCreatedAt());
    }

    public PageResponse<DiscountBudgetResponse> list(DiscountBudgetFilter filter, DiscountBudgetSort sort, int page,
                                                     int size) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        DiscountBudgetGridQuery.Page found = gridQuery.page(filter, sort, boundedPage, boundedSize);
        Map<Long, String> names = names(found.rows().stream().map(DiscountBudgetGridQuery.Row::createdByPersonId).toList());
        List<DiscountBudgetResponse> items = found.rows().stream()
                .map(row -> DiscountBudgetResponse.of(row.id(), row.category(), row.year(), row.quarter(),
                        row.periodStart(), row.periodEnd(), row.totals(), row.version(), row.createdByPersonId(),
                        names.get(row.createdByPersonId()), row.createdAt()))
                .toList();
        return new PageResponse<>(items, boundedPage, boundedSize, found.total());
    }

    public DiscountBudgetFacetsResponse facets(DiscountBudgetFilter filter) {
        DiscountBudgetGridQuery.Facets facets = gridQuery.facets(filter);
        List<DiscountBudgetFacetsResponse.CategoryFacet> category = Arrays.stream(DiscountBudgetCategory.values())
                .map(value -> new DiscountBudgetFacetsResponse.CategoryFacet(value,
                        facets.category().getOrDefault(value, 0L))).toList();
        List<DiscountBudgetFacetsResponse.NumberFacet> year = facets.year().entrySet().stream()
                .map(entry -> new DiscountBudgetFacetsResponse.NumberFacet(entry.getKey(), entry.getValue()))
                .sorted((left, right) -> Integer.compare(right.value(), left.value())).toList();
        List<DiscountBudgetFacetsResponse.NumberFacet> quarter = IntStream.rangeClosed(1, 4)
                .mapToObj(value -> new DiscountBudgetFacetsResponse.NumberFacet(value,
                        facets.quarter().getOrDefault(value, 0L))).toList();
        return new DiscountBudgetFacetsResponse(facets.total(), category, year, quarter);
    }

    public PageResponse<DiscountBudgetEntryResponse> listEntries(Long budgetId, DiscountBudgetEntryFilter filter,
                                                                 DiscountBudgetEntrySort sort, int page, int size) {
        DiscountBudget budget = requireBudget(budgetId);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        DiscountBudgetEntryGridQuery.Page found = entryGridQuery.page(budgetId, filter, sort, boundedPage, boundedSize);
        Map<Long, String> names = names(found.rows().stream().map(DiscountBudgetEntryGridQuery.Row::createdByPersonId)
                .toList());
        List<DiscountBudgetEntryResponse> items = found.rows().stream()
                .map(row -> new DiscountBudgetEntryResponse(row.id(), row.type(), row.exception(),
                        Money.of(row.amount(), budget.getLimit().currency()), row.reason(), row.createdByPersonId(),
                        names.get(row.createdByPersonId()), row.createdAt()))
                .toList();
        return new PageResponse<>(items, boundedPage, boundedSize, found.total());
    }

    public DiscountBudgetEntryFacetsResponse entryFacets(Long budgetId, DiscountBudgetEntryFilter filter) {
        requireBudget(budgetId);
        DiscountBudgetEntryGridQuery.Facets facets = entryGridQuery.facets(budgetId, filter);
        List<DiscountBudgetEntryFacetsResponse.TypeFacet> type = Arrays.stream(DiscountBudgetEntryType.values())
                .map(value -> new DiscountBudgetEntryFacetsResponse.TypeFacet(value,
                        facets.type().getOrDefault(value, 0L))).toList();
        List<DiscountBudgetEntryFacetsResponse.ExceptionFacet> exception = List.of(
                new DiscountBudgetEntryFacetsResponse.ExceptionFacet(true, facets.exceptional()),
                new DiscountBudgetEntryFacetsResponse.ExceptionFacet(false, facets.ordinary()));
        return new DiscountBudgetEntryFacetsResponse(facets.total(), type, exception);
    }

    private DiscountBudget requireBudget(Long budgetId) {
        return budgetRepository.findById(budgetId).orElseThrow(() -> new DiscountBudgetNotFoundException(budgetId));
    }

    private Map<Long, String> names(List<Long> personIds) {
        return personNameFinder.findFullNamesByPersonId(personIds.stream().collect(Collectors.toCollection(HashSet::new)));
    }
}
