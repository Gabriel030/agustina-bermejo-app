package com.red_escuela.backend.feedback.dto;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackFacets;

import java.util.List;

public record PlatformFeedbackFacetsResponse(List<PlatformFeedbackScreenFacetResponse> screen, List<PlatformFeedbackInstituteFacetResponse> institute,
                                             List<String> environment, List<String> role) {

    public static PlatformFeedbackFacetsResponse of(PlatformFeedbackFacets facets) {
        List<PlatformFeedbackScreenFacetResponse> screens = facets.screens().stream()
                .map(screen -> new PlatformFeedbackScreenFacetResponse(screen.pattern(), screen.name()))
                .toList();
        List<PlatformFeedbackInstituteFacetResponse> institutes = facets.institutes().stream()
                .map(institute -> new PlatformFeedbackInstituteFacetResponse(institute.id(), institute.name()))
                .toList();
        return new PlatformFeedbackFacetsResponse(screens, institutes, facets.environments(), facets.roles());
    }
}
