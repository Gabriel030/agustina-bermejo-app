package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.AdminCommandOutcome;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminCommandOutcomeRequest(@NotNull Long commandId, boolean applied, @Size(max = 60) String rejectionCode) {

    public AdminCommandOutcome toDomain() {
        return new AdminCommandOutcome(commandId, applied, rejectionCode);
    }
}
