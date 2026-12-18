package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ContactType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record ProspectContactFacetsResponse(
        long total,
        List<ContactTypeFacet> type,
        List<ContactAuthorFacet> author,
        boolean authorTruncated) {

    public record ContactTypeFacet(ContactType value, long count) {
    }

    public record ContactAuthorFacet(@Schema(nullable = true) Long personId, @Schema(nullable = true) String label, long count) {
    }
}
