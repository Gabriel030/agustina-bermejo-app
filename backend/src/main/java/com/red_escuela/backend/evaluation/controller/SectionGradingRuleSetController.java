package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.domain.ClosureSectionKind;
import com.red_escuela.backend.evaluation.dto.SectionGradingRuleSetResponse;
import com.red_escuela.backend.evaluation.usecase.gradingrules.GetSectionGradingRuleSetCommand;
import com.red_escuela.backend.evaluation.usecase.gradingrules.GetSectionGradingRuleSetUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SectionGradingRuleSetController {

    private static final String READ = "evaluation.read_evaluation_settings";

    private final GetSectionGradingRuleSetUseCase getUseCase;

    public SectionGradingRuleSetController(GetSectionGradingRuleSetUseCase getUseCase) {
        this.getUseCase = getUseCase;
    }

    @GetMapping("/program-sections/{id}/grading-rule-set")
    @RequiresPermission(code = READ)
    public SectionGradingRuleSetResponse getProgramSectionRuleSet(@PathVariable Long id) {
        return getUseCase.getSectionGradingRuleSet(new GetSectionGradingRuleSetCommand(ClosureSectionKind.PROGRAM, id));
    }

    @GetMapping("/course-sections/{id}/grading-rule-set")
    @RequiresPermission(code = READ)
    public SectionGradingRuleSetResponse getCourseSectionRuleSet(@PathVariable Long id) {
        return getUseCase.getSectionGradingRuleSet(new GetSectionGradingRuleSetCommand(ClosureSectionKind.COURSE, id));
    }
}
