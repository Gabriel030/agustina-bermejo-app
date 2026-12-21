package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingValidation;
import java.util.List;

public record PlanMappingValidationResponse(boolean publishable, List<PlanMappingIssueResponse> errors,
                                            List<PlanMappingIssueResponse> warnings) {

    public static PlanMappingValidationResponse from(PlanMappingValidation validation) {
        return new PlanMappingValidationResponse(validation.publishable(),
                validation.errors().stream().map(PlanMappingIssueResponse::from).toList(),
                validation.warnings().stream().map(PlanMappingIssueResponse::from).toList());
    }
}
