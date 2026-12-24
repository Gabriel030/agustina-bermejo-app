package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.shared.validation.RequestLimits;
import com.red_escuela.backend.shared.validation.SelfValidatingRequest;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

public record UpdateCurriculumPlanRequest(
        String name, LocalDate validFrom, LocalDate graduationDeadline,
        Integer totalYears,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer totalCreditsRequired, Integer totalHoursRequired,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long resolutionId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean usesCredits) implements SelfValidatingRequest {
    public UpdateCurriculumPlanRequest {
        RequestLimits.requireMaxLength("name", name, RequestLimits.SHORT_TEXT);
        RequestLimits.requireAtMost("totalYears", totalYears, 20);
        RequestLimits.requireAtMost("totalCreditsRequired", totalCreditsRequired, 10000);
        RequestLimits.requireAtMost("totalHoursRequired", totalHoursRequired, 100000);
    }

    public UpdateCurriculumPlanRequest(String name, LocalDate validFrom, LocalDate graduationDeadline,
                                       Integer totalYears, Integer totalCreditsRequired, Integer totalHoursRequired) {
        this(name, validFrom, graduationDeadline, totalYears, totalCreditsRequired, totalHoursRequired, null, null);
    }

    public UpdateCurriculumPlanRequest(String name, LocalDate validFrom, LocalDate graduationDeadline,
                                       Integer totalYears, Integer totalCreditsRequired, Integer totalHoursRequired,
                                       Long resolutionId) {
        this(name, validFrom, graduationDeadline, totalYears, totalCreditsRequired, totalHoursRequired, resolutionId, null);
    }

    public boolean changesTotals() {
        return totalYears != null || totalCreditsRequired != null || totalHoursRequired != null || usesCredits != null;
    }
}
