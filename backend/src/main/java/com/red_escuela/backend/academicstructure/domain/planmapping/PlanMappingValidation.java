package com.red_escuela.backend.academicstructure.domain.planmapping;

import java.util.List;

public record PlanMappingValidation(List<PlanMappingIssue> errors, List<PlanMappingIssue> warnings) {

    public PlanMappingValidation {
        errors = List.copyOf(errors);
        warnings = List.copyOf(warnings);
    }

    public boolean hasCoverageGaps() {
        return errors.stream().anyMatch(error -> error.code().isCoverage());
    }

    public boolean publishable() {
        return errors.isEmpty();
    }
}
