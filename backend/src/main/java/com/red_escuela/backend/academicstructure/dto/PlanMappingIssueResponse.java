package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingIssue;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingIssueCode;
import io.swagger.v3.oas.annotations.media.Schema;

public record PlanMappingIssueResponse(PlanMappingIssueCode code, @Schema(nullable = true) Long subjectId, String message) {

    public static PlanMappingIssueResponse from(PlanMappingIssue issue) {
        return new PlanMappingIssueResponse(issue.code(), issue.subjectId(), issue.message());
    }
}
