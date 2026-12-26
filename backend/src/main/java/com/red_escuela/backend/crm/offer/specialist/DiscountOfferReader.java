package com.red_escuela.backend.crm.offer.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetBalance;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetLine;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetBalanceFinder;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferFilter;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferSort;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferStatus;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferCatalogItemResponse;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferEstimateResponse;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferFacetsResponse;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferResponse;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferTermsRequest;
import com.red_escuela.backend.crm.offer.entity.DiscountOffer;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferNotFoundException;
import com.red_escuela.backend.crm.offer.repository.DiscountOfferGridQuery;
import com.red_escuela.backend.crm.offer.repository.DiscountOfferRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.module.DiscountCatalogItem;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class DiscountOfferReader {

    private static final int NAME_SEARCH_LIMIT = 100;

    private final DiscountOfferRepository offerRepository;
    private final DiscountOfferGridQuery gridQuery;
    private final DiscountOfferEstimator estimator;
    private final DiscountBudgetBalanceFinder balanceFinder;
    private final PersonNameFinder personNameFinder;
    private final StudentFinder studentFinder;

    public DiscountOfferReader(DiscountOfferRepository offerRepository, DiscountOfferGridQuery gridQuery, DiscountOfferEstimator estimator,
                               DiscountBudgetBalanceFinder balanceFinder, PersonNameFinder personNameFinder, StudentFinder studentFinder) {
        this.offerRepository = offerRepository;
        this.gridQuery = gridQuery;
        this.estimator = estimator;
        this.balanceFinder = balanceFinder;
        this.personNameFinder = personNameFinder;
        this.studentFinder = studentFinder;
    }

    public DiscountOfferResponse get(Long offerId) {
        DiscountOffer offer = offerRepository.findById(offerId).orElseThrow(() -> new DiscountOfferNotFoundException(offerId));
        return responses(List.of(offer)).get(0);
    }

    public PageResponse<DiscountOfferResponse> list(DiscountOfferFilter filter, DiscountOfferSort sort, int page, int size) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        DiscountOfferGridQuery.Page found = gridQuery.page(filter, studentScope(filter), sort, boundedPage, boundedSize);
        Map<Long, DiscountOffer> byId = offerRepository.findAllById(found.ids()).stream()
                .collect(Collectors.toMap(DiscountOffer::getId, Function.identity()));
        List<DiscountOffer> ordered = found.ids().stream().map(byId::get).toList();
        return new PageResponse<>(responses(ordered), boundedPage, boundedSize, found.total());
    }

    public DiscountOfferFacetsResponse facets(DiscountOfferFilter filter) {
        DiscountOfferGridQuery.Facets facets = gridQuery.facets(filter, studentScope(filter));
        List<DiscountOfferFacetsResponse.StatusFacet> status = Arrays.stream(DiscountOfferStatus.values())
                .map(value -> new DiscountOfferFacetsResponse.StatusFacet(value, facets.status().getOrDefault(value, 0L))).toList();
        List<DiscountOfferFacetsResponse.CategoryFacet> category = Arrays.stream(DiscountBudgetCategory.values())
                .map(value -> new DiscountOfferFacetsResponse.CategoryFacet(value, facets.category().getOrDefault(value, 0L))).toList();
        List<DiscountOfferFacetsResponse.OverBudgetFacet> overBudget = List.of(
                new DiscountOfferFacetsResponse.OverBudgetFacet(true, facets.overBudget()),
                new DiscountOfferFacetsResponse.OverBudgetFacet(false, facets.withinBudget()));
        Map<Long, String> names = personNameFinder.findFullNamesByPersonId(new HashSet<>(facets.requestedBy().keySet()));
        List<DiscountOfferFacetsResponse.RequesterFacet> requestedBy = facets.requestedBy().entrySet().stream()
                .map(entry -> new DiscountOfferFacetsResponse.RequesterFacet(entry.getKey(), names.get(entry.getKey()), entry.getValue())).toList();
        return new DiscountOfferFacetsResponse(facets.total(), status, category, overBudget, requestedBy);
    }

    public List<DiscountOfferCatalogItemResponse> catalog(DiscountBudgetCategory category) {
        return estimator.catalog(category).stream().map(DiscountOfferReader::toCatalogResponse).toList();
    }

    public DiscountOfferEstimateResponse estimate(DiscountBudgetCategory category, Long discountDefinitionId, Long programId, Long courseId,
                                                  DiscountOfferTermsRequest terms, Integer coveredInstallments) {
        DiscountOfferQuote quote = estimator.quote(category, discountDefinitionId, programId, courseId, terms, coveredInstallments);
        Optional<DiscountBudgetBalance> balance = balanceFinder.findCurrent(quote.budgetLine());
        boolean comparable = balance.map(found -> found.remaining().currency() == quote.cost().currency()).orElse(false);
        boolean overBudget = comparable && !balance.get().covers(quote.cost());
        return new DiscountOfferEstimateResponse(quote.cost(), balance.isPresent(), balance.map(DiscountBudgetBalance::remaining).orElse(null), overBudget);
    }

    private Set<Long> studentScope(DiscountOfferFilter filter) {
        if (filter.query() == null || filter.query().isBlank()) {
            return null;
        }
        Set<Long> studentIds = new HashSet<>();
        personNameFinder.findInstitutePersonIdsByNameContaining(filter.query().trim(), NAME_SEARCH_LIMIT)
                .forEach(personId -> studentFinder.findIdByPersonId(personId).ifPresent(studentIds::add));
        return studentIds;
    }

    private List<DiscountOfferResponse> responses(List<DiscountOffer> offers) {
        Map<Long, String> studentNames = personNameFinder.findFullNamesByStudentId(
                offers.stream().map(DiscountOffer::getStudentId).collect(Collectors.toCollection(HashSet::new)));
        Set<Long> personIds = new HashSet<>();
        offers.forEach(offer -> {
            personIds.add(offer.getRequestedByPersonId());
            if (offer.getDecidedByPersonId() != null) {
                personIds.add(offer.getDecidedByPersonId());
            }
        });
        Map<Long, String> personNames = personNameFinder.findFullNamesByPersonId(personIds);
        Map<DiscountBudgetLine, Optional<Money>> balances = new EnumMap<>(DiscountBudgetLine.class);
        List<DiscountOfferResponse> responses = new ArrayList<>();
        for (DiscountOffer offer : offers) {
            Money balance = offer.getStatus() == DiscountOfferStatus.REQUESTED
                    ? balances.computeIfAbsent(offer.getBudgetLine(), line -> balanceFinder.findCurrent(line).map(DiscountBudgetBalance::remaining))
                            .orElse(null)
                    : null;
            responses.add(toResponse(offer, studentNames, personNames, balance));
        }
        return responses;
    }

    private static DiscountOfferResponse toResponse(DiscountOffer offer, Map<Long, String> studentNames, Map<Long, String> personNames,
                                                    Money categoryBalance) {
        return new DiscountOfferResponse(offer.getId(), offer.getStudentId(), studentNames.get(offer.getStudentId()), offer.getCategory(),
                offer.getDiscountDefinitionId(), offer.getDiscountName(), offer.getProgramId(), offer.getCourseId(),
                offer.getCoveredInstallments(),
                offer.getTermsPercentage(), offer.getTermsAmount(),
                offer.getEstimatedCost(), offer.isOverBudget(), categoryBalance, offer.getStatus(), offer.isReservedAsException(),
                offer.getDecisionReason(), offer.getRequestedByPersonId(), personNames.get(offer.getRequestedByPersonId()),
                offer.getRequestedAt(), offer.getDecidedByPersonId(),
                offer.getDecidedByPersonId() == null ? null : personNames.get(offer.getDecidedByPersonId()), offer.getDecidedAt(),
                offer.getExpiresAt(), offer.getGrantFailureMessage(), offer.getVersion());
    }

    private static DiscountOfferCatalogItemResponse toCatalogResponse(DiscountCatalogItem item) {
        return new DiscountOfferCatalogItemResponse(item.discountDefinitionId(), item.name(),
                item.terms().flatMap(terms -> terms.percentage()).orElse(null),
                item.terms().flatMap(terms -> terms.amount()).orElse(null),
                item.scope().map(scope -> scope.programId()).orElse(null), item.scope().map(scope -> scope.courseId()).orElse(null),
                item.kind().orElseThrow());
    }
}
