package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.dto.AssignGradingRuleSetRequest;
import com.red_escuela.backend.academicstructure.dto.AssignGradingRuleSetToSubjectsRequest;
import com.red_escuela.backend.academicstructure.dto.GradingRuleSetAssignmentResponse;
import com.red_escuela.backend.academicstructure.dto.SubjectGradingRuleSetAssignmentResponse;
import com.red_escuela.backend.academicstructure.usecase.AssignGradingRuleSetToCourseSubjectCommand;
import com.red_escuela.backend.academicstructure.usecase.AssignGradingRuleSetToCourseSubjectUseCase;
import com.red_escuela.backend.academicstructure.usecase.AssignGradingRuleSetToSectionCommand;
import com.red_escuela.backend.academicstructure.usecase.AssignGradingRuleSetToSectionUseCase;
import com.red_escuela.backend.academicstructure.usecase.AssignGradingRuleSetToSubjectsUseCase;
import com.red_escuela.backend.academicstructure.usecase.PreviewSubjectGradingRuleSetAssignmentUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GradingRuleSetAssignmentController {

    private static final String MANAGE = "evaluation.manage_grading_rules";

    private final PreviewSubjectGradingRuleSetAssignmentUseCase previewSubjectAssignment;
    private final AssignGradingRuleSetToSubjectsUseCase assignToSubjects;
    private final AssignGradingRuleSetToCourseSubjectUseCase assignToCourseSubject;
    private final AssignGradingRuleSetToSectionUseCase assignToSection;

    public GradingRuleSetAssignmentController(PreviewSubjectGradingRuleSetAssignmentUseCase previewSubjectAssignment,
                                              AssignGradingRuleSetToSubjectsUseCase assignToSubjects,
                                              AssignGradingRuleSetToCourseSubjectUseCase assignToCourseSubject,
                                              AssignGradingRuleSetToSectionUseCase assignToSection) {
        this.previewSubjectAssignment = previewSubjectAssignment;
        this.assignToSubjects = assignToSubjects;
        this.assignToCourseSubject = assignToCourseSubject;
        this.assignToSection = assignToSection;
    }

    @PostMapping("/subjects/grading-rule-set-assignments/preview")
    @RequiresPermission(code = MANAGE)
    public SubjectGradingRuleSetAssignmentResponse previewSubjects(@Valid @RequestBody AssignGradingRuleSetToSubjectsRequest request) {
        return previewSubjectAssignment.execute(request);
    }

    @PostMapping("/subjects/grading-rule-set-assignments")
    @RequiresPermission(code = MANAGE)
    public SubjectGradingRuleSetAssignmentResponse assignToSubjects(@Valid @RequestBody AssignGradingRuleSetToSubjectsRequest request) {
        return assignToSubjects.execute(request);
    }

    @PutMapping("/course-subjects/{id}/grading-rule-set")
    @RequiresPermission(code = MANAGE)
    public GradingRuleSetAssignmentResponse assignToCourseSubject(@PathVariable Long id, @Valid @RequestBody AssignGradingRuleSetRequest request) {
        return assignToCourseSubject.execute(new AssignGradingRuleSetToCourseSubjectCommand(id, request.gradingRuleSetId()));
    }

    @PutMapping("/program-sections/{id}/grading-rule-set")
    @RequiresPermission(code = MANAGE)
    public GradingRuleSetAssignmentResponse assignToProgramSection(@PathVariable Long id, @Valid @RequestBody AssignGradingRuleSetRequest request) {
        return assignToSection.execute(new AssignGradingRuleSetToSectionCommand(SectionKind.PROGRAM, id, request.gradingRuleSetId()));
    }

    @PutMapping("/course-sections/{id}/grading-rule-set")
    @RequiresPermission(code = MANAGE)
    public GradingRuleSetAssignmentResponse assignToCourseSection(@PathVariable Long id, @Valid @RequestBody AssignGradingRuleSetRequest request) {
        return assignToSection.execute(new AssignGradingRuleSetToSectionCommand(SectionKind.COURSE, id, request.gradingRuleSetId()));
    }
}
