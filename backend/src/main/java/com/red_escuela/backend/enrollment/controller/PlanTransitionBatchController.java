package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.enrollment.dto.PlanTransitionApplyResponse;
import com.red_escuela.backend.enrollment.usecase.plantransition.ApplyPlanTransitionBatchUseCase;
import com.red_escuela.backend.enrollment.usecase.plantransition.ApplyPlanTransitionCandidateUseCase;
import com.red_escuela.backend.enrollment.usecase.plantransition.DecidePlanTransitionCandidatesUseCase;
import com.red_escuela.backend.enrollment.usecase.plantransition.SubmitPlanTransitionBatchUseCase;
import com.red_escuela.backend.enrollment.usecase.plantransition.ReturnPlanTransitionBatchUseCase;
import com.red_escuela.backend.enrollment.usecase.plantransition.ApprovePlanTransitionBatchUseCase;
import com.red_escuela.backend.enrollment.dto.PlanTransitionDecisionRequest;
import com.red_escuela.backend.enrollment.dto.PlanTransitionDecisionResultResponse;
import com.red_escuela.backend.enrollment.dto.ReturnPlanTransitionBatchRequest;
import org.springframework.web.bind.annotation.PutMapping;
import com.red_escuela.backend.enrollment.dto.CreatePlanTransitionBatchRequest;
import com.red_escuela.backend.enrollment.dto.PlanTransitionBatchResponse;
import com.red_escuela.backend.enrollment.dto.PlanTransitionCandidateDetailResponse;
import com.red_escuela.backend.enrollment.dto.PlanTransitionCandidateSummaryResponse;
import com.red_escuela.backend.enrollment.policy.TransitionCategory;
import com.red_escuela.backend.enrollment.policy.TransitionVerdict;
import com.red_escuela.backend.enrollment.usecase.plantransition.CreatePlanTransitionBatchCommand;
import com.red_escuela.backend.enrollment.usecase.plantransition.CreatePlanTransitionBatchUseCase;
import com.red_escuela.backend.enrollment.usecase.plantransition.GeneratePlanTransitionPreviewUseCase;
import com.red_escuela.backend.enrollment.usecase.plantransition.GetPlanTransitionBatchUseCase;
import com.red_escuela.backend.enrollment.usecase.plantransition.GetPlanTransitionCandidateCommand;
import com.red_escuela.backend.enrollment.usecase.plantransition.GetPlanTransitionCandidateUseCase;
import com.red_escuela.backend.enrollment.usecase.plantransition.ListPlanTransitionCandidatesCommand;
import com.red_escuela.backend.enrollment.usecase.plantransition.ListPlanTransitionCandidatesUseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PlanTransitionBatchController {

    private final CreatePlanTransitionBatchUseCase createPlanTransitionBatchUseCase;
    private final GeneratePlanTransitionPreviewUseCase generatePlanTransitionPreviewUseCase;
    private final GetPlanTransitionBatchUseCase getPlanTransitionBatchUseCase;
    private final ListPlanTransitionCandidatesUseCase listPlanTransitionCandidatesUseCase;
    private final GetPlanTransitionCandidateUseCase getPlanTransitionCandidateUseCase;

    private final DecidePlanTransitionCandidatesUseCase decidePlanTransitionCandidatesUseCase;
    private final SubmitPlanTransitionBatchUseCase submitPlanTransitionBatchUseCase;
    private final ReturnPlanTransitionBatchUseCase returnPlanTransitionBatchUseCase;
    private final ApprovePlanTransitionBatchUseCase approvePlanTransitionBatchUseCase;

    private final ApplyPlanTransitionBatchUseCase applyPlanTransitionBatchUseCase;
    private final ApplyPlanTransitionCandidateUseCase applyPlanTransitionCandidateUseCase;

    public PlanTransitionBatchController(CreatePlanTransitionBatchUseCase createPlanTransitionBatchUseCase,
                                         GeneratePlanTransitionPreviewUseCase generatePlanTransitionPreviewUseCase,
                                         GetPlanTransitionBatchUseCase getPlanTransitionBatchUseCase,
                                         ListPlanTransitionCandidatesUseCase listPlanTransitionCandidatesUseCase,
                                         GetPlanTransitionCandidateUseCase getPlanTransitionCandidateUseCase,
                                         DecidePlanTransitionCandidatesUseCase decidePlanTransitionCandidatesUseCase,
                                         SubmitPlanTransitionBatchUseCase submitPlanTransitionBatchUseCase,
                                         ReturnPlanTransitionBatchUseCase returnPlanTransitionBatchUseCase,
                                         ApprovePlanTransitionBatchUseCase approvePlanTransitionBatchUseCase,
                                         ApplyPlanTransitionBatchUseCase applyPlanTransitionBatchUseCase,
                                         ApplyPlanTransitionCandidateUseCase applyPlanTransitionCandidateUseCase) {
        this.applyPlanTransitionBatchUseCase = applyPlanTransitionBatchUseCase;
        this.applyPlanTransitionCandidateUseCase = applyPlanTransitionCandidateUseCase;
        this.createPlanTransitionBatchUseCase = createPlanTransitionBatchUseCase;
        this.generatePlanTransitionPreviewUseCase = generatePlanTransitionPreviewUseCase;
        this.getPlanTransitionBatchUseCase = getPlanTransitionBatchUseCase;
        this.listPlanTransitionCandidatesUseCase = listPlanTransitionCandidatesUseCase;
        this.getPlanTransitionCandidateUseCase = getPlanTransitionCandidateUseCase;
        this.decidePlanTransitionCandidatesUseCase = decidePlanTransitionCandidatesUseCase;
        this.submitPlanTransitionBatchUseCase = submitPlanTransitionBatchUseCase;
        this.returnPlanTransitionBatchUseCase = returnPlanTransitionBatchUseCase;
        this.approvePlanTransitionBatchUseCase = approvePlanTransitionBatchUseCase;
    }

    @PostMapping("/plan-transition-batches")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "academicstructure.resolution_map")
    public PlanTransitionBatchResponse create(@Valid @RequestBody CreatePlanTransitionBatchRequest request) {
        return createPlanTransitionBatchUseCase.createPlanTransitionBatch(
                new CreatePlanTransitionBatchCommand(request.fromPlanId(), request.toPlanId(), request.notes()));
    }

    @PostMapping("/plan-transition-batches/{id}/preview")
    @RequiresPermission(code = "academicstructure.resolution_map")
    public PlanTransitionBatchResponse generatePreview(@PathVariable Long id) {
        return generatePlanTransitionPreviewUseCase.generatePlanTransitionPreview(id);
    }

    @PutMapping("/plan-transition-batches/{id}/decisions")
    @RequiresPermission(code = "academicstructure.resolution_map")
    public PlanTransitionDecisionResultResponse decide(@PathVariable Long id,
                                                       @Valid @RequestBody PlanTransitionDecisionRequest request) {
        return decidePlanTransitionCandidatesUseCase.decidePlanTransitionCandidates(id, request);
    }

    @PostMapping("/plan-transition-batches/{id}/submit")
    @RequiresPermission(code = "academicstructure.resolution_map")
    public PlanTransitionBatchResponse submit(@PathVariable Long id) {
        return submitPlanTransitionBatchUseCase.submitPlanTransitionBatch(id);
    }

    @PostMapping("/plan-transition-batches/{id}/return")
    @RequiresPermission(code = "academicstructure.resolution_apply")
    public PlanTransitionBatchResponse returnToReview(@PathVariable Long id,
                                                      @Valid @RequestBody ReturnPlanTransitionBatchRequest request) {
        return returnPlanTransitionBatchUseCase.returnPlanTransitionBatch(id, request.notes());
    }

    @PostMapping("/plan-transition-batches/{id}/approve")
    @RequiresPermission(code = "academicstructure.resolution_apply")
    public PlanTransitionBatchResponse approve(@PathVariable Long id) {
        return approvePlanTransitionBatchUseCase.approvePlanTransitionBatch(id);
    }

    @PostMapping("/plan-transition-batches/{id}/apply")
    @RequiresPermission(code = "academicstructure.resolution_apply")
    public PlanTransitionApplyResponse apply(@PathVariable Long id) {
        return applyPlanTransitionBatchUseCase.applyPlanTransitionBatch(id);
    }

    @PostMapping("/plan-transition-batches/{id}/candidates/{candidateId}/apply")
    @RequiresPermission(code = "academicstructure.resolution_apply")
    public PlanTransitionApplyResponse applyCandidate(@PathVariable Long id, @PathVariable Long candidateId) {
        return applyPlanTransitionCandidateUseCase.applyPlanTransitionCandidate(id, candidateId);
    }

    @GetMapping("/plan-transition-batches/{id}")
    @RequiresPermission(code = "academicstructure.resolution_view")
    public PlanTransitionBatchResponse get(@PathVariable Long id) {
        return getPlanTransitionBatchUseCase.getPlanTransitionBatch(id);
    }

    @GetMapping("/plan-transition-batches/{id}/candidates")
    @RequiresPermission(code = "academicstructure.resolution_view")
    public PageResponse<PlanTransitionCandidateSummaryResponse> listCandidates(@PathVariable Long id,
                                                                              @RequestParam(required = false) Long cohortId,
                                                                              @RequestParam(required = false) Integer entryYear,
                                                                              @RequestParam(required = false) TransitionCategory category,
                                                                              @RequestParam(required = false) TransitionVerdict verdict,
                                                                              @RequestParam(defaultValue = "0") int page,
                                                                              @RequestParam(defaultValue = "25") int size) {
        return listPlanTransitionCandidatesUseCase.listPlanTransitionCandidates(
                new ListPlanTransitionCandidatesCommand(id, cohortId, entryYear, category, verdict, page, size));
    }

    @GetMapping("/plan-transition-batches/{id}/candidates/{candidateId}")
    @RequiresPermission(code = "academicstructure.resolution_view")
    public PlanTransitionCandidateDetailResponse getCandidate(@PathVariable Long id, @PathVariable Long candidateId) {
        return getPlanTransitionCandidateUseCase.getPlanTransitionCandidate(
                new GetPlanTransitionCandidateCommand(id, candidateId));
    }
}
