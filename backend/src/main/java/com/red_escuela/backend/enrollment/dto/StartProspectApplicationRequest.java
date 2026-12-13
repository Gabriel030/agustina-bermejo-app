package com.red_escuela.backend.enrollment.dto;

import jakarta.validation.constraints.NotNull;

public record StartProspectApplicationRequest(@NotNull Long programId, @NotNull Long cohortId) {
}
