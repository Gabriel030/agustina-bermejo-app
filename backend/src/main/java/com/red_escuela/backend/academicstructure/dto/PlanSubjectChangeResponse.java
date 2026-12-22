package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanSubjectChange;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanSubjectField;
import io.swagger.v3.oas.annotations.media.Schema;

public record PlanSubjectChangeResponse(PlanSubjectField field, @Schema(nullable = true) String before,
                                        @Schema(nullable = true) String after) {

    public static PlanSubjectChangeResponse from(PlanSubjectChange change) {
        return new PlanSubjectChangeResponse(change.field(), change.before(), change.after());
    }
}
