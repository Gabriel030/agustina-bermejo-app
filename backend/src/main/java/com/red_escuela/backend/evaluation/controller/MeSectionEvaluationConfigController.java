package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.evaluation.domain.SectionRef;
import com.red_escuela.backend.evaluation.dto.SectionEvaluationConfigResponse;
import com.red_escuela.backend.evaluation.dto.UpdateSectionEvaluationConfigRequest;
import com.red_escuela.backend.evaluation.usecase.sectionconfig.GetMySectionEvaluationConfigCommand;
import com.red_escuela.backend.evaluation.usecase.sectionconfig.GetMySectionEvaluationConfigUseCase;
import com.red_escuela.backend.evaluation.usecase.sectionconfig.ListMyCourseSectionEvaluationConfigsUseCase;
import com.red_escuela.backend.evaluation.usecase.sectionconfig.ListMySectionEvaluationConfigsUseCase;
import com.red_escuela.backend.evaluation.usecase.sectionconfig.SaveSectionEvaluationConfigDraftCommand;
import com.red_escuela.backend.evaluation.usecase.sectionconfig.SaveSectionEvaluationConfigDraftUseCase;
import com.red_escuela.backend.evaluation.usecase.sectionconfig.SubmitSectionEvaluationConfigForApprovalCommand;
import com.red_escuela.backend.evaluation.usecase.sectionconfig.SubmitSectionEvaluationConfigForApprovalUseCase;
import com.red_escuela.backend.academicstructure.service.CurrentInstructorService;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class MeSectionEvaluationConfigController {

    private final ListMySectionEvaluationConfigsUseCase listMySectionEvaluationConfigsUseCase;
    private final ListMyCourseSectionEvaluationConfigsUseCase listMyCourseSectionEvaluationConfigsUseCase;
    private final GetMySectionEvaluationConfigUseCase getMySectionEvaluationConfigUseCase;
    private final SaveSectionEvaluationConfigDraftUseCase saveSectionEvaluationConfigDraftUseCase;
    private final SubmitSectionEvaluationConfigForApprovalUseCase submitSectionEvaluationConfigForApprovalUseCase;
    private final CurrentInstructorService currentInstructorService;

    public MeSectionEvaluationConfigController(
            ListMySectionEvaluationConfigsUseCase listMySectionEvaluationConfigsUseCase,
            ListMyCourseSectionEvaluationConfigsUseCase listMyCourseSectionEvaluationConfigsUseCase,
            GetMySectionEvaluationConfigUseCase getMySectionEvaluationConfigUseCase,
            SaveSectionEvaluationConfigDraftUseCase saveSectionEvaluationConfigDraftUseCase,
            SubmitSectionEvaluationConfigForApprovalUseCase submitSectionEvaluationConfigForApprovalUseCase,
            CurrentInstructorService currentInstructorService) {
        this.listMySectionEvaluationConfigsUseCase = listMySectionEvaluationConfigsUseCase;
        this.listMyCourseSectionEvaluationConfigsUseCase = listMyCourseSectionEvaluationConfigsUseCase;
        this.getMySectionEvaluationConfigUseCase = getMySectionEvaluationConfigUseCase;
        this.saveSectionEvaluationConfigDraftUseCase = saveSectionEvaluationConfigDraftUseCase;
        this.submitSectionEvaluationConfigForApprovalUseCase = submitSectionEvaluationConfigForApprovalUseCase;
        this.currentInstructorService = currentInstructorService;
    }

    @GetMapping("/me/section-evaluation-configs")
    @RequiresPermission(code = "evaluation.read_own_section_evaluation_configs")
    public List<SectionEvaluationConfigResponse> mySections() {
        return listMySectionEvaluationConfigsUseCase.list(currentInstructorService.resolveCurrentInstructor().getId());
    }

    @GetMapping("/me/section-evaluation-configs/{sectionId}")
    @RequiresPermission(code = "evaluation.read_own_section_evaluation_configs")
    public SectionEvaluationConfigResponse get(@PathVariable Long sectionId) {
        Instructor instructor = currentInstructorService.resolveCurrentInstructor();
        return getMySectionEvaluationConfigUseCase.get(new GetMySectionEvaluationConfigCommand(sectionId, instructor.getId()));
    }

    @PutMapping("/me/section-evaluation-configs/{sectionId}")
    @RequiresPermission(code = "evaluation.manage_own_section_evaluation_configs")
    public SectionEvaluationConfigResponse saveDraft(
            @PathVariable Long sectionId, @Valid @RequestBody UpdateSectionEvaluationConfigRequest request) {
        Instructor instructor = currentInstructorService.resolveCurrentInstructor();
        return saveSectionEvaluationConfigDraftUseCase.save(
                new SaveSectionEvaluationConfigDraftCommand(sectionId, instructor.getId(), request));
    }

    @PostMapping("/me/section-evaluation-configs/{sectionId}/submit")
    @RequiresPermission(code = "evaluation.manage_own_section_evaluation_configs")
    public SectionEvaluationConfigResponse submitForApproval(@PathVariable Long sectionId) {
        Instructor instructor = currentInstructorService.resolveCurrentInstructor();
        return submitSectionEvaluationConfigForApprovalUseCase.submit(
                new SubmitSectionEvaluationConfigForApprovalCommand(sectionId, instructor.getId()));
    }

    @GetMapping("/me/course-section-evaluation-configs")
    @RequiresPermission(code = "evaluation.read_own_section_evaluation_configs")
    public List<SectionEvaluationConfigResponse> myCourseSections() {
        return listMyCourseSectionEvaluationConfigsUseCase.list(currentInstructorService.resolveCurrentInstructor().getId());
    }

    @GetMapping("/me/course-section-evaluation-configs/{courseSectionId}")
    @RequiresPermission(code = "evaluation.read_own_section_evaluation_configs")
    public SectionEvaluationConfigResponse getCourseSection(@PathVariable Long courseSectionId) {
        Instructor instructor = currentInstructorService.resolveCurrentInstructor();
        return getMySectionEvaluationConfigUseCase.get(
                new GetMySectionEvaluationConfigCommand(SectionRef.course(courseSectionId), instructor.getId()));
    }

    @PutMapping("/me/course-section-evaluation-configs/{courseSectionId}")
    @RequiresPermission(code = "evaluation.manage_own_section_evaluation_configs")
    public SectionEvaluationConfigResponse saveCourseSectionDraft(
            @PathVariable Long courseSectionId, @Valid @RequestBody UpdateSectionEvaluationConfigRequest request) {
        Instructor instructor = currentInstructorService.resolveCurrentInstructor();
        return saveSectionEvaluationConfigDraftUseCase.save(
                new SaveSectionEvaluationConfigDraftCommand(SectionRef.course(courseSectionId), instructor.getId(), request));
    }

    @PostMapping("/me/course-section-evaluation-configs/{courseSectionId}/submit")
    @RequiresPermission(code = "evaluation.manage_own_section_evaluation_configs")
    public SectionEvaluationConfigResponse submitCourseSectionForApproval(@PathVariable Long courseSectionId) {
        Instructor instructor = currentInstructorService.resolveCurrentInstructor();
        return submitSectionEvaluationConfigForApprovalUseCase.submit(
                new SubmitSectionEvaluationConfigForApprovalCommand(SectionRef.course(courseSectionId), instructor.getId()));
    }
}
