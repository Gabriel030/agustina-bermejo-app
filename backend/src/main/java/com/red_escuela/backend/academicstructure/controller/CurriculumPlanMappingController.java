package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.CreateCurriculumPlanMappingRequest;
import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingResponse;
import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingSummaryResponse;
import com.red_escuela.backend.academicstructure.dto.CurriculumPlanPrecheckResponse;
import com.red_escuela.backend.academicstructure.dto.ReplaceCurriculumPlanMappingItemsRequest;
import com.red_escuela.backend.academicstructure.dto.ReturnCurriculumPlanMappingRequest;
import com.red_escuela.backend.academicstructure.usecase.planmapping.CreateCurriculumPlanMappingCommand;
import com.red_escuela.backend.academicstructure.usecase.planmapping.CreateCurriculumPlanMappingUseCase;
import com.red_escuela.backend.academicstructure.usecase.planmapping.GetCurriculumPlanMappingUseCase;
import com.red_escuela.backend.academicstructure.usecase.planmapping.GetCurriculumPlanPrecheckUseCase;
import com.red_escuela.backend.academicstructure.usecase.planmapping.ListCurriculumPlanMappingsUseCase;
import com.red_escuela.backend.academicstructure.usecase.planmapping.PublishCurriculumPlanMappingUseCase;
import com.red_escuela.backend.academicstructure.usecase.planmapping.RefreshCurriculumPlanMappingProposalsUseCase;
import com.red_escuela.backend.academicstructure.usecase.planmapping.ReplaceCurriculumPlanMappingItemsCommand;
import com.red_escuela.backend.academicstructure.usecase.planmapping.ReplaceCurriculumPlanMappingItemsUseCase;
import com.red_escuela.backend.academicstructure.usecase.planmapping.ReturnCurriculumPlanMappingCommand;
import com.red_escuela.backend.academicstructure.usecase.planmapping.ReturnCurriculumPlanMappingUseCase;
import com.red_escuela.backend.academicstructure.usecase.planmapping.SubmitCurriculumPlanMappingUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CurriculumPlanMappingController {

    private final GetCurriculumPlanPrecheckUseCase getCurriculumPlanPrecheckUseCase;
    private final ListCurriculumPlanMappingsUseCase listCurriculumPlanMappingsUseCase;
    private final CreateCurriculumPlanMappingUseCase createCurriculumPlanMappingUseCase;
    private final GetCurriculumPlanMappingUseCase getCurriculumPlanMappingUseCase;
    private final ReplaceCurriculumPlanMappingItemsUseCase replaceCurriculumPlanMappingItemsUseCase;
    private final RefreshCurriculumPlanMappingProposalsUseCase refreshCurriculumPlanMappingProposalsUseCase;
    private final PublishCurriculumPlanMappingUseCase publishCurriculumPlanMappingUseCase;
    private final SubmitCurriculumPlanMappingUseCase submitCurriculumPlanMappingUseCase;
    private final ReturnCurriculumPlanMappingUseCase returnCurriculumPlanMappingUseCase;

    public CurriculumPlanMappingController(GetCurriculumPlanPrecheckUseCase getCurriculumPlanPrecheckUseCase,
                                           ListCurriculumPlanMappingsUseCase listCurriculumPlanMappingsUseCase,
                                           CreateCurriculumPlanMappingUseCase createCurriculumPlanMappingUseCase,
                                           GetCurriculumPlanMappingUseCase getCurriculumPlanMappingUseCase,
                                           ReplaceCurriculumPlanMappingItemsUseCase replaceCurriculumPlanMappingItemsUseCase,
                                           RefreshCurriculumPlanMappingProposalsUseCase refreshCurriculumPlanMappingProposalsUseCase,
                                           PublishCurriculumPlanMappingUseCase publishCurriculumPlanMappingUseCase,
                                           SubmitCurriculumPlanMappingUseCase submitCurriculumPlanMappingUseCase,
                                           ReturnCurriculumPlanMappingUseCase returnCurriculumPlanMappingUseCase) {
        this.getCurriculumPlanPrecheckUseCase = getCurriculumPlanPrecheckUseCase;
        this.listCurriculumPlanMappingsUseCase = listCurriculumPlanMappingsUseCase;
        this.createCurriculumPlanMappingUseCase = createCurriculumPlanMappingUseCase;
        this.getCurriculumPlanMappingUseCase = getCurriculumPlanMappingUseCase;
        this.replaceCurriculumPlanMappingItemsUseCase = replaceCurriculumPlanMappingItemsUseCase;
        this.refreshCurriculumPlanMappingProposalsUseCase = refreshCurriculumPlanMappingProposalsUseCase;
        this.publishCurriculumPlanMappingUseCase = publishCurriculumPlanMappingUseCase;
        this.submitCurriculumPlanMappingUseCase = submitCurriculumPlanMappingUseCase;
        this.returnCurriculumPlanMappingUseCase = returnCurriculumPlanMappingUseCase;
    }

    @GetMapping("/curriculum-plans/{id}/precheck")
    @RequiresPermission(code = "academicstructure.resolution_view")
    public CurriculumPlanPrecheckResponse precheck(@PathVariable Long id) {
        return getCurriculumPlanPrecheckUseCase.getCurriculumPlanPrecheck(id);
    }

    @GetMapping("/curriculum-plans/{id}/mappings")
    @RequiresPermission(code = "academicstructure.resolution_view")
    public List<CurriculumPlanMappingSummaryResponse> list(@PathVariable Long id) {
        return listCurriculumPlanMappingsUseCase.listCurriculumPlanMappings(id);
    }

    @PostMapping("/curriculum-plans/{id}/mappings")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "academicstructure.resolution_map")
    public CurriculumPlanMappingResponse create(@PathVariable Long id,
                                                @Valid @RequestBody CreateCurriculumPlanMappingRequest request) {
        return createCurriculumPlanMappingUseCase.createCurriculumPlanMapping(
                new CreateCurriculumPlanMappingCommand(request.fromPlanId(), id));
    }

    @GetMapping("/curriculum-plan-mappings/{id}")
    @RequiresPermission(code = "academicstructure.resolution_view")
    public CurriculumPlanMappingResponse get(@PathVariable Long id) {
        return getCurriculumPlanMappingUseCase.getCurriculumPlanMapping(id);
    }

    @PutMapping("/curriculum-plan-mappings/{id}/items")
    @RequiresPermission(code = "academicstructure.resolution_map")
    public CurriculumPlanMappingResponse replaceItems(@PathVariable Long id,
                                                      @Valid @RequestBody ReplaceCurriculumPlanMappingItemsRequest request) {
        return replaceCurriculumPlanMappingItemsUseCase.replaceCurriculumPlanMappingItems(
                new ReplaceCurriculumPlanMappingItemsCommand(id, request.toRows()));
    }

    @PostMapping("/curriculum-plan-mappings/{id}/refresh-proposals")
    @RequiresPermission(code = "academicstructure.resolution_map")
    public CurriculumPlanMappingResponse refreshProposals(@PathVariable Long id) {
        return refreshCurriculumPlanMappingProposalsUseCase.refreshCurriculumPlanMappingProposals(id);
    }

    @PostMapping("/curriculum-plan-mappings/{id}/submit")
    @RequiresPermission(code = "academicstructure.resolution_map")
    public CurriculumPlanMappingResponse submit(@PathVariable Long id) {
        return submitCurriculumPlanMappingUseCase.submitCurriculumPlanMapping(id);
    }

    @PostMapping("/curriculum-plan-mappings/{id}/publish")
    @RequiresPermission(code = "academicstructure.resolution_apply")
    public CurriculumPlanMappingResponse publish(@PathVariable Long id) {
        return publishCurriculumPlanMappingUseCase.publishCurriculumPlanMapping(id);
    }

    @PostMapping("/curriculum-plan-mappings/{id}/return")
    @RequiresPermission(code = "academicstructure.resolution_apply")
    public CurriculumPlanMappingResponse returnToDraft(@PathVariable Long id,
                                                       @Valid @RequestBody ReturnCurriculumPlanMappingRequest request) {
        return returnCurriculumPlanMappingUseCase.returnCurriculumPlanMapping(
                new ReturnCurriculumPlanMappingCommand(id, request.notes()));
    }
}
