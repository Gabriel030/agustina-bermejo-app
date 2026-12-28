package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.GradingRuleSetAssignmentResponse;
import com.red_escuela.backend.academicstructure.service.SectionGradingRuleSetAssigner;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class AssignGradingRuleSetToSectionService implements AssignGradingRuleSetToSectionUseCase {

    private final SectionGradingRuleSetAssigner assigner;

    public AssignGradingRuleSetToSectionService(SectionGradingRuleSetAssigner assigner) {
        this.assigner = assigner;
    }

    @Override
    public GradingRuleSetAssignmentResponse execute(AssignGradingRuleSetToSectionCommand command) {
        return assigner.assignToSection(command.kind(), command.sectionId(), command.gradingRuleSetId());
    }
}
