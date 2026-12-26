package com.red_escuela.backend.academicstructure.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record UpdateProgramCohortRequest(
        @NotNull LocalDate admissionStart, @NotNull LocalDate admissionEnd, @NotNull LocalDate cursadaStart) {
}
