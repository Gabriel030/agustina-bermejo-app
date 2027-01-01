package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.api.ProgramCohortView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public record ProgramCohortCatalogResponse(Long id, Long programId, String label, Integer ordenEnAnio, LocalDate cursadaStart,
                                           LocalDate admissionStart, LocalDate admissionEnd, boolean admissionOpen,
                                           String intake, Long planId, String planName, @Schema(nullable = true) LocalDateTime openedAt,
                                           List<ResponsiblePreceptor> responsiblePreceptors,
                                           @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) LocalDateTime deactivatedAt) {

    public record ResponsiblePreceptor(Long id, String name) {
    }

    private static final DateTimeFormatter LABEL_FMT = DateTimeFormatter.ofPattern("MMMM yyyy", new Locale("es", "AR"));

    public static ProgramCohortCatalogResponse from(ProgramCohortView cohort, Long programId, LocalDate today, List<ResponsiblePreceptor> responsiblePreceptors) {
        String label = cohort.cursadaStart() != null
                ? cohort.cursadaStart().format(LABEL_FMT).substring(0, 1).toUpperCase()
                  + cohort.cursadaStart().format(LABEL_FMT).substring(1)
                : null;
        int orden = cohort.intake() == CohortIntake.SECOND ? 2 : 1;
        return new ProgramCohortCatalogResponse(
                cohort.id(),
                programId,
                label,
                orden,
                cohort.cursadaStart(),
                cohort.admissionStart(),
                cohort.admissionEnd(),
                cohort.isAdmissionOpenOn(today),
                cohort.intake().name(),
                cohort.planId(),
                cohort.planName(),
                cohort.openedAt(),
                responsiblePreceptors,
                cohort.deactivatedAt());
    }
}
