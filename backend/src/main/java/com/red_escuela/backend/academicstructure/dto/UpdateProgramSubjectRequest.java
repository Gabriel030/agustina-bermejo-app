package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.shared.validation.RequestLimits;
import com.red_escuela.backend.shared.validation.SelfValidatingRequest;
import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.entity.SubjectRecurrence;
import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateProgramSubjectRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer curricularYear,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) CurricularTerm curricularTerm,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer credits,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) SubjectRecurrence subjectRecurrence,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer sortOrder,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long electiveGroupId) implements SelfValidatingRequest {
    public UpdateProgramSubjectRequest {
        RequestLimits.requireAtMost("credits", credits, 1000);
        RequestLimits.requireAtMost("curricularYear", curricularYear, 20);
        RequestLimits.requireAtMost("sortOrder", sortOrder, 10000);
    }
}
