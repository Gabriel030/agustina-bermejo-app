package com.red_escuela.backend.billing.annualupfront.dto;

import com.red_escuela.backend.billing.annualupfront.service.AnnualUpfrontTermsView;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public record AuditedAnnualUpfrontTermsResponse(Integer versionNumber, String version, String text, @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long publishedByPersonId, @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String publishedByName, LocalDateTime publishedAt, boolean current) {

    public static AuditedAnnualUpfrontTermsResponse from(AnnualUpfrontTermsView view) {
        return new AuditedAnnualUpfrontTermsResponse(view.versionNumber(), view.version(), view.text(), view.publishedByPersonId(), view.publishedByName(), view.publishedAt(), view.current());
    }
}
