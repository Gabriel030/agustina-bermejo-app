package com.red_escuela.backend.billing.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.academicstructure.api.ProgramCohortView;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProgramCohortResponse(Long id, String code, String intake, LocalDate admissionStart, LocalDate admissionEnd, LocalDate cursadaStart, String createdByName, LocalDateTime createdAt,
                                    @JsonProperty("entryFeeDiscountPoints") Percentage entryFeeDiscountPercent, Long planId) {

    public record CohortWithCreator(ProgramCohortView cohort, String createdByName) {
    }

    public static ProgramCohortResponse from(CohortWithCreator details, Percentage entryFeeDiscount) {
        ProgramCohortView cohort = details.cohort();
        return new ProgramCohortResponse(
                cohort.id(), cohort.code(), cohort.intake().name(), cohort.admissionStart(), cohort.admissionEnd(), cohort.cursadaStart(),
                details.createdByName(), cohort.createdAt(), entryFeeDiscount, cohort.planId());
    }
}
