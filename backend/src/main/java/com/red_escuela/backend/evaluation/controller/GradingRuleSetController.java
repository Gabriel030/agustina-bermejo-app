package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.dto.CreateGradingRuleSetRequest;
import com.red_escuela.backend.evaluation.entity.GradingRuleFamily;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetFilter;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetSummaryResponse;
import com.red_escuela.backend.evaluation.dto.SaveGradingRuleSetDraftRequest;
import com.red_escuela.backend.evaluation.usecase.gradingrules.CopyGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.CreateGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.GetGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.ListGradingRuleSetsUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.PublishGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.RetireGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.SaveGradingRuleSetDraftCommand;
import com.red_escuela.backend.evaluation.usecase.gradingrules.SaveGradingRuleSetDraftUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class GradingRuleSetController {

    private static final String READ = "evaluation.read_evaluation_settings";
    private static final String MANAGE = "evaluation.manage_grading_rules";

    private final ListGradingRuleSetsUseCase listUseCase;
    private final GetGradingRuleSetUseCase getUseCase;
    private final CreateGradingRuleSetUseCase createUseCase;
    private final SaveGradingRuleSetDraftUseCase saveDraftUseCase;
    private final PublishGradingRuleSetUseCase publishUseCase;
    private final CopyGradingRuleSetUseCase copyUseCase;
    private final RetireGradingRuleSetUseCase retireUseCase;

    public GradingRuleSetController(ListGradingRuleSetsUseCase listUseCase, GetGradingRuleSetUseCase getUseCase,
                                    CreateGradingRuleSetUseCase createUseCase, SaveGradingRuleSetDraftUseCase saveDraftUseCase,
                                    PublishGradingRuleSetUseCase publishUseCase, CopyGradingRuleSetUseCase copyUseCase,
                                    RetireGradingRuleSetUseCase retireUseCase) {
        this.listUseCase = listUseCase;
        this.getUseCase = getUseCase;
        this.createUseCase = createUseCase;
        this.saveDraftUseCase = saveDraftUseCase;
        this.publishUseCase = publishUseCase;
        this.copyUseCase = copyUseCase;
        this.retireUseCase = retireUseCase;
    }

    @GetMapping("/grading-rule-sets")
    @RequiresPermission(code = READ)
    public List<GradingRuleSetSummaryResponse> list(@RequestParam(required = false) GradingRuleFamily family) {
        return listUseCase.listGradingRuleSets(new GradingRuleSetFilter(family));
    }

    @GetMapping("/grading-rule-sets/{id}")
    @RequiresPermission(code = READ)
    public GradingRuleSetDetailResponse get(@PathVariable Long id) {
        return getUseCase.getGradingRuleSet(id);
    }

    @PostMapping("/grading-rule-sets")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = MANAGE)
    public GradingRuleSetDetailResponse create(@Valid @RequestBody CreateGradingRuleSetRequest request) {
        return createUseCase.createGradingRuleSet(request);
    }

    @PutMapping("/grading-rule-sets/{id}/draft")
    @RequiresPermission(code = MANAGE)
    public GradingRuleSetDetailResponse saveDraft(@PathVariable Long id, @Valid @RequestBody SaveGradingRuleSetDraftRequest request) {
        return saveDraftUseCase.saveGradingRuleSetDraft(new SaveGradingRuleSetDraftCommand(id, request));
    }

    @PostMapping("/grading-rule-sets/{id}/publish")
    @RequiresPermission(code = MANAGE)
    public GradingRuleSetDetailResponse publish(@PathVariable Long id) {
        return publishUseCase.publishGradingRuleSet(id);
    }

    @PostMapping("/grading-rule-sets/{id}/copy")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = MANAGE)
    public GradingRuleSetDetailResponse copy(@PathVariable Long id) {
        return copyUseCase.copyGradingRuleSet(id);
    }

    @PostMapping("/grading-rule-sets/{id}/retire")
    @RequiresPermission(code = MANAGE)
    public GradingRuleSetDetailResponse retire(@PathVariable Long id) {
        return retireUseCase.retireGradingRuleSet(id);
    }
}
