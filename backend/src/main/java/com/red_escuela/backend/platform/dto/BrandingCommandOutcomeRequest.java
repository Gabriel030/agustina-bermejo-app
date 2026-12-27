package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.BrandingCommandOutcome;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BrandingCommandOutcomeRequest(@NotNull Long commandId, boolean applied, @Size(max = 60) String rejectionCode) {

    public BrandingCommandOutcome toDomain() {
        return new BrandingCommandOutcome(commandId, applied, rejectionCode);
    }
}
