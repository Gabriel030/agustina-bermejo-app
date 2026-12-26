package com.red_escuela.backend.billing.annualupfront.dto;

import com.red_escuela.backend.billing.annualupfront.service.AnnualUpfrontCurrentTerms;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record AnnualUpfrontCurrentTermsResponse(Integer versionNumber, String version, LocalDateTime publishedAt,
                                                @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String publishedByName,
                                                @Schema(description = "Alumnos distintos que pidieron el pago anual aceptando esta versión") long acceptedCount) {

    public static AnnualUpfrontCurrentTermsResponse from(AnnualUpfrontCurrentTerms current) {
        return new AnnualUpfrontCurrentTermsResponse(current.terms().versionNumber(), current.terms().version(), current.terms().publishedAt(),
                current.terms().publishedByName(), current.acceptedCount());
    }
}
