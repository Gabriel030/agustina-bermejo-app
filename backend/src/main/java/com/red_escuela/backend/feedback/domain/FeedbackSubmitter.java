package com.red_escuela.backend.feedback.domain;

import java.util.Locale;
import java.util.Set;

public record FeedbackSubmitter(Long personId, Set<String> roleNames, String reporterName, String reporterEmail) {

    public boolean holdsRole(String activeRole) {
        String normalizedRole = activeRole.toLowerCase(Locale.ROOT);
        return roleNames.stream().anyMatch(roleName -> roleName.toLowerCase(Locale.ROOT).equals(normalizedRole));
    }
}
