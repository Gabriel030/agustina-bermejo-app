package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ContactType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record ProspectContactFacetsResponse(
        long total,
        List<TypeFacet> type,
        List<AuthorFacet> author,
        boolean authorTruncated) {

    public record TypeFacet(ContactType value, long count) {
    }

    public record AuthorFacet(@Schema(nullable = true) Long personId, @Schema(nullable = true) String label, long count) {
    }
}
