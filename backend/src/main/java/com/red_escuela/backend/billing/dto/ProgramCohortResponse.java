package com.red_escuela.backend.billing.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProgramCohortResponse(Long id, String code, String intake, LocalDate admissionStart, LocalDate admissionEnd, LocalDate cursadaStart, String createdByName, LocalDateTime createdAt,
                                    @JsonProperty("entryFeeDiscountPoints") Percentage entryFeeDiscountPercent, Long planId) {

    public static ProgramCohortResponse from(ProgramCohort cohort, Percentage entryFeeDiscount) {
        return new ProgramCohortResponse(
                cohort.getId(), null, cohort.getIntake().name(), cohort.getAdmissionStart(), cohort.getAdmissionEnd(), cohort.getCursadaStart(),
                cohort.getCreatedBy().getName() + " " + cohort.getCreatedBy().getLastname(), cohort.getCreatedAt(),
                entryFeeDiscount, cohort.getPlan().getId());
    }

    public ProgramCohortResponse withCode(String code) {
        return new ProgramCohortResponse(id, code, intake, admissionStart, admissionEnd, cursadaStart, createdByName, createdAt, entryFeeDiscountPercent, planId);
    }
}
