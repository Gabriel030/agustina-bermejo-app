package com.red_escuela.backend.crm.offer.controller;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferFilter;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferSort;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferStatus;
import com.red_escuela.backend.crm.offer.dto.DecideDiscountOfferRequest;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferApprovalThresholdResponse;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferCatalogItemResponse;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferEstimateResponse;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferFacetsResponse;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferResponse;
import com.red_escuela.backend.crm.offer.dto.EstimateDiscountOfferRequest;
import com.red_escuela.backend.crm.offer.dto.RequestDiscountOfferRequest;
import com.red_escuela.backend.crm.offer.dto.UpdateDiscountOfferApprovalThresholdRequest;
import com.red_escuela.backend.crm.offer.usecase.ApproveDiscountOfferCommand;
import com.red_escuela.backend.crm.offer.usecase.ApproveDiscountOfferExceptionCommand;
import com.red_escuela.backend.crm.offer.usecase.ApproveDiscountOfferExceptionUseCase;
import com.red_escuela.backend.crm.offer.usecase.ApproveDiscountOfferUseCase;
import com.red_escuela.backend.crm.offer.usecase.ChangeDiscountOfferApprovalThresholdUseCase;
import com.red_escuela.backend.crm.offer.usecase.EstimateDiscountOfferCommand;
import com.red_escuela.backend.crm.offer.usecase.EstimateDiscountOfferUseCase;
import com.red_escuela.backend.crm.offer.usecase.GetDiscountOfferApprovalThresholdUseCase;
import com.red_escuela.backend.crm.offer.usecase.GetDiscountOfferCommand;
import com.red_escuela.backend.crm.offer.usecase.GetDiscountOfferFacetsCommand;
import com.red_escuela.backend.crm.offer.usecase.GetDiscountOfferFacetsUseCase;
import com.red_escuela.backend.crm.offer.usecase.GetDiscountOfferUseCase;
import com.red_escuela.backend.crm.offer.usecase.ListDiscountOfferCatalogCommand;
import com.red_escuela.backend.crm.offer.usecase.ListDiscountOfferCatalogUseCase;
import com.red_escuela.backend.crm.offer.usecase.ListDiscountOffersCommand;
import com.red_escuela.backend.crm.offer.usecase.ListDiscountOffersUseCase;
import com.red_escuela.backend.crm.offer.usecase.RejectDiscountOfferCommand;
import com.red_escuela.backend.crm.offer.usecase.RejectDiscountOfferUseCase;
import com.red_escuela.backend.crm.offer.usecase.RequestDiscountOfferCommand;
import com.red_escuela.backend.crm.offer.usecase.RequestDiscountOfferUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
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

@RestController
@RequiresModule(RequiresModule.CRM)
@RequestMapping("/discount-offers")
public class DiscountOfferController {

    private final EstimateDiscountOfferUseCase estimateUseCase;
    private final ListDiscountOfferCatalogUseCase catalogUseCase;
    private final RequestDiscountOfferUseCase requestUseCase;
    private final GetDiscountOfferUseCase getUseCase;
    private final ListDiscountOffersUseCase listUseCase;
    private final GetDiscountOfferFacetsUseCase facetsUseCase;
    private final ApproveDiscountOfferUseCase approveUseCase;
    private final ApproveDiscountOfferExceptionUseCase approveExceptionUseCase;
    private final RejectDiscountOfferUseCase rejectUseCase;
    private final GetDiscountOfferApprovalThresholdUseCase getThresholdUseCase;
    private final ChangeDiscountOfferApprovalThresholdUseCase changeThresholdUseCase;

    public DiscountOfferController(EstimateDiscountOfferUseCase estimateUseCase, ListDiscountOfferCatalogUseCase catalogUseCase,
                                   RequestDiscountOfferUseCase requestUseCase, GetDiscountOfferUseCase getUseCase,
                                   ListDiscountOffersUseCase listUseCase, GetDiscountOfferFacetsUseCase facetsUseCase,
                                   ApproveDiscountOfferUseCase approveUseCase, ApproveDiscountOfferExceptionUseCase approveExceptionUseCase,
                                   RejectDiscountOfferUseCase rejectUseCase,
                                   GetDiscountOfferApprovalThresholdUseCase getThresholdUseCase,
                                   ChangeDiscountOfferApprovalThresholdUseCase changeThresholdUseCase) {
        this.estimateUseCase = estimateUseCase;
        this.catalogUseCase = catalogUseCase;
        this.requestUseCase = requestUseCase;
        this.getUseCase = getUseCase;
        this.listUseCase = listUseCase;
        this.facetsUseCase = facetsUseCase;
        this.approveUseCase = approveUseCase;
        this.approveExceptionUseCase = approveExceptionUseCase;
        this.rejectUseCase = rejectUseCase;
        this.getThresholdUseCase = getThresholdUseCase;
        this.changeThresholdUseCase = changeThresholdUseCase;
    }

    @GetMapping("/catalog")
    @RequiresPermission(code = "crm.request_discount_offer")
    public List<DiscountOfferCatalogItemResponse> listDiscountOfferCatalog(@RequestParam DiscountBudgetCategory category) {
        return catalogUseCase.listDiscountOfferCatalog(new ListDiscountOfferCatalogCommand(category));
    }

    @PostMapping("/estimate")
    @RequiresPermission(code = "crm.request_discount_offer")
    public DiscountOfferEstimateResponse estimateDiscountOffer(@Valid @RequestBody EstimateDiscountOfferRequest request) {
        return estimateUseCase.estimateDiscountOffer(new EstimateDiscountOfferCommand(request.category(), request.discountDefinitionId(),
                request.programId(), request.courseId(), request.terms(), request.coveredInstallments()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "crm.request_discount_offer")
    public DiscountOfferResponse requestDiscountOffer(@Valid @RequestBody RequestDiscountOfferRequest request) {
        return requestUseCase.requestDiscountOffer(new RequestDiscountOfferCommand(request.studentId(), request.category(),
                request.discountDefinitionId(), request.programId(), request.courseId(), request.terms(), request.coveredInstallments()));
    }

    @GetMapping("/{id}")
    @RequiresPermission(code = "crm.read_budget")
    public DiscountOfferResponse getDiscountOffer(@PathVariable Long id) {
        return getUseCase.getDiscountOffer(new GetDiscountOfferCommand(id));
    }

    @GetMapping
    @RequiresPermission(code = "crm.read_budget")
    public PageResponse<DiscountOfferResponse> listDiscountOffers(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) List<DiscountBudgetCategory> categories,
            @RequestParam(required = false) List<DiscountOfferStatus> statuses,
            @RequestParam(required = false) Boolean overBudget,
            @RequestParam(required = false) List<Long> requestedByPersonIds,
            @RequestParam(required = false) BigDecimal costFrom,
            @RequestParam(required = false) BigDecimal costTo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestedTo,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return listUseCase.listDiscountOffers(new ListDiscountOffersCommand(DiscountOfferFilter.of(q, studentId, categories, statuses,
                overBudget, requestedByPersonIds, costFrom, costTo, requestedFrom, requestedTo), DiscountOfferSort.parse(sort), page, size));
    }

    @GetMapping("/facets")
    @RequiresPermission(code = "crm.read_budget")
    public DiscountOfferFacetsResponse getDiscountOfferFacets(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) List<DiscountBudgetCategory> categories,
            @RequestParam(required = false) List<DiscountOfferStatus> statuses,
            @RequestParam(required = false) Boolean overBudget,
            @RequestParam(required = false) List<Long> requestedByPersonIds,
            @RequestParam(required = false) BigDecimal costFrom,
            @RequestParam(required = false) BigDecimal costTo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestedTo) {
        return facetsUseCase.getDiscountOfferFacets(new GetDiscountOfferFacetsCommand(DiscountOfferFilter.of(q, studentId, categories,
                statuses, overBudget, requestedByPersonIds, costFrom, costTo, requestedFrom, requestedTo)));
    }

    @GetMapping("/approval-threshold")
    @RequiresPermission(code = "crm.approve_discount_offer")
    public DiscountOfferApprovalThresholdResponse getDiscountOfferApprovalThreshold() {
        return getThresholdUseCase.getDiscountOfferApprovalThreshold();
    }

    @PutMapping("/approval-threshold")
    @RequiresPermission(code = "crm.configure_discount_offer_threshold")
    public DiscountOfferApprovalThresholdResponse changeDiscountOfferApprovalThreshold(
            @Valid @RequestBody UpdateDiscountOfferApprovalThresholdRequest request) {
        return changeThresholdUseCase.changeDiscountOfferApprovalThreshold(request.thresholdPercent());
    }

    @PostMapping("/{id}/approve")
    @RequiresPermission(code = "crm.approve_discount_offer")
    public DiscountOfferResponse approveDiscountOffer(@PathVariable Long id, @Valid @RequestBody DecideDiscountOfferRequest request) {
        return approveUseCase.approveDiscountOffer(new ApproveDiscountOfferCommand(id, request.version()));
    }

    @PostMapping("/{id}/approve-exception")
    @RequiresPermission(code = "crm.approve_budget_exception")
    public DiscountOfferResponse approveDiscountOfferException(@PathVariable Long id, @Valid @RequestBody DecideDiscountOfferRequest request) {
        return approveExceptionUseCase.approveDiscountOfferException(
                new ApproveDiscountOfferExceptionCommand(id, request.version(), request.reason()));
    }

    @PostMapping("/{id}/reject")
    @RequiresPermission(code = "crm.approve_discount_offer")
    public DiscountOfferResponse rejectDiscountOffer(@PathVariable Long id, @Valid @RequestBody DecideDiscountOfferRequest request) {
        return rejectUseCase.rejectDiscountOffer(new RejectDiscountOfferCommand(id, request.version(), request.reason()));
    }
}
