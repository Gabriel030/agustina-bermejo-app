package com.red_escuela.backend.feedback.domain;

import java.util.List;

public record PlatformFeedbackFacets(List<PlatformFeedbackScreenFacet> screens, List<PlatformFeedbackInstituteFacet> institutes,
                                     List<String> environments, List<String> roles) {
}
