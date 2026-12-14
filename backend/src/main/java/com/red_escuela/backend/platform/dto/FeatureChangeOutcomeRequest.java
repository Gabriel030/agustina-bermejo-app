package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.FeatureChangeOutcome;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FeatureChangeOutcomeRequest(@NotNull Long changeId, boolean applied, @Size(max = 60) String rejectionCode) {

    public FeatureChangeOutcome toDomain() {
        return new FeatureChangeOutcome(changeId, applied, rejectionCode);
    }
}
