package com.red_escuela.backend.crm.budget.controller;

import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryFilter;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntrySort;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetFilter;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetSort;
import com.red_escuela.backend.crm.budget.dto.ChangeDiscountBudgetLimitRequest;
import com.red_escuela.backend.crm.budget.dto.CreateDiscountBudgetRequest;
import com.red_escuela.backend.crm.budget.dto.DiscountBudgetEntryFacetsResponse;
import com.red_escuela.backend.crm.budget.dto.DiscountBudgetEntryResponse;
import com.red_escuela.backend.crm.budget.dto.DiscountBudgetFacetsResponse;
import com.red_escuela.backend.crm.budget.dto.DiscountBudgetResponse;
import com.red_escuela.backend.crm.budget.usecase.ChangeDiscountBudgetLimitCommand;
import com.red_escuela.backend.crm.budget.usecase.ChangeDiscountBudgetLimitUseCase;
import com.red_escuela.backend.crm.budget.usecase.CreateDiscountBudgetCommand;
import com.red_escuela.backend.crm.budget.usecase.CreateDiscountBudgetUseCase;
import com.red_escuela.backend.crm.budget.usecase.GetDiscountBudgetEntryFacetsCommand;
import com.red_escuela.backend.crm.budget.usecase.GetDiscountBudgetEntryFacetsUseCase;
import com.red_escuela.backend.crm.budget.usecase.GetDiscountBudgetFacetsUseCase;
import com.red_escuela.backend.crm.budget.usecase.GetDiscountBudgetUseCase;
import com.red_escuela.backend.crm.budget.usecase.ListDiscountBudgetEntriesCommand;
import com.red_escuela.backend.crm.budget.usecase.ListDiscountBudgetEntriesUseCase;
import com.red_escuela.backend.crm.budget.usecase.ListDiscountBudgetsCommand;
import com.red_escuela.backend.crm.budget.usecase.ListDiscountBudgetsUseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RequiresModule(RequiresModule.CRM)
@RestController
@RequestMapping("/discount-budgets")
public class DiscountBudgetController {

    private final CreateDiscountBudgetUseCase createUseCase;
    private final ChangeDiscountBudgetLimitUseCase changeLimitUseCase;
    private final GetDiscountBudgetUseCase getUseCase;
    private final ListDiscountBudgetsUseCase listUseCase;
    private final GetDiscountBudgetFacetsUseCase facetsUseCase;
    private final ListDiscountBudgetEntriesUseCase listEntriesUseCase;
    private final GetDiscountBudgetEntryFacetsUseCase entryFacetsUseCase;

    public DiscountBudgetController(CreateDiscountBudgetUseCase createUseCase,
                                    ChangeDiscountBudgetLimitUseCase changeLimitUseCase,
                                    GetDiscountBudgetUseCase getUseCase, ListDiscountBudgetsUseCase listUseCase,
                                    GetDiscountBudgetFacetsUseCase facetsUseCase,
                                    ListDiscountBudgetEntriesUseCase listEntriesUseCase,
                                    GetDiscountBudgetEntryFacetsUseCase entryFacetsUseCase) {
        this.createUseCase = createUseCase;
        this.changeLimitUseCase = changeLimitUseCase;
        this.getUseCase = getUseCase;
        this.listUseCase = listUseCase;
        this.facetsUseCase = facetsUseCase;
        this.listEntriesUseCase = listEntriesUseCase;
        this.entryFacetsUseCase = entryFacetsUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "crm.manage_budget")
    public DiscountBudgetResponse createDiscountBudget(@Valid @RequestBody CreateDiscountBudgetRequest request) {
        return createUseCase.createDiscountBudget(new CreateDiscountBudgetCommand(request.category(), request.year(),
                request.quarter(), request.limit()));
    }

    @PutMapping("/{id}")
    @RequiresPermission(code = "crm.manage_budget")
    public DiscountBudgetResponse changeDiscountBudgetLimit(@PathVariable Long id,
                                                            @Valid @RequestBody ChangeDiscountBudgetLimitRequest request) {
        return changeLimitUseCase.changeDiscountBudgetLimit(
                new ChangeDiscountBudgetLimitCommand(id, request.limit(), request.version()));
    }

    @GetMapping("/{id}")
    @RequiresPermission(code = "crm.read_budget")
    public DiscountBudgetResponse getDiscountBudget(@PathVariable Long id) {
        return getUseCase.getDiscountBudget(id);
    }

    @GetMapping
    @RequiresPermission(code = "crm.read_budget")
    public PageResponse<DiscountBudgetResponse> listDiscountBudgets(
            @RequestParam(required = false) List<DiscountBudgetCategory> categories,
            @RequestParam(required = false) List<Integer> years,
            @RequestParam(required = false) List<Integer> quarters,
            @RequestParam(required = false) BigDecimal limitFrom,
            @RequestParam(required = false) BigDecimal limitTo,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return listUseCase.listDiscountBudgets(new ListDiscountBudgetsCommand(
                DiscountBudgetFilter.of(categories, years, quarters, limitFrom, limitTo), DiscountBudgetSort.parse(sort),
                page, size));
    }

    @GetMapping("/facets")
    @RequiresPermission(code = "crm.read_budget")
    public DiscountBudgetFacetsResponse getDiscountBudgetFacets(
            @RequestParam(required = false) List<DiscountBudgetCategory> categories,
            @RequestParam(required = false) List<Integer> years,
            @RequestParam(required = false) List<Integer> quarters,
            @RequestParam(required = false) BigDecimal limitFrom,
            @RequestParam(required = false) BigDecimal limitTo) {
        return facetsUseCase.getDiscountBudgetFacets(
                DiscountBudgetFilter.of(categories, years, quarters, limitFrom, limitTo));
    }

    @GetMapping("/{id}/entries")
    @RequiresPermission(code = "crm.read_budget")
    public PageResponse<DiscountBudgetEntryResponse> listDiscountBudgetEntries(
            @PathVariable Long id,
            @RequestParam(required = false) List<DiscountBudgetEntryType> types,
            @RequestParam(required = false) Boolean exception,
            @RequestParam(required = false) String reason,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdTo,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return listEntriesUseCase.listDiscountBudgetEntries(new ListDiscountBudgetEntriesCommand(id,
                DiscountBudgetEntryFilter.of(types, exception, reason, createdFrom, createdTo),
                DiscountBudgetEntrySort.parse(sort), page, size));
    }

    @GetMapping("/{id}/entries/facets")
    @RequiresPermission(code = "crm.read_budget")
    public DiscountBudgetEntryFacetsResponse getDiscountBudgetEntryFacets(
            @PathVariable Long id,
            @RequestParam(required = false) List<DiscountBudgetEntryType> types,
            @RequestParam(required = false) Boolean exception,
            @RequestParam(required = false) String reason,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdTo) {
        return entryFacetsUseCase.getDiscountBudgetEntryFacets(new GetDiscountBudgetEntryFacetsCommand(id,
                DiscountBudgetEntryFilter.of(types, exception, reason, createdFrom, createdTo)));
    }
}
