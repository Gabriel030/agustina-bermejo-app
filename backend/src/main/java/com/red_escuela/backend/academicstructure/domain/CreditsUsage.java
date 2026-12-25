package com.red_escuela.backend.academicstructure.domain;

public final class CreditsUsage {

    private CreditsUsage() {
    }

    public static int creditsOf(boolean usesCredits, Integer requestedCredits, String field) {
        if (usesCredits) {
            return requestedCredits == null ? 0 : requestedCredits;
        }
        if (requestedCredits != null && requestedCredits > 0) {
            throw CreditsNotAllowedException.of(field, requestedCredits);
        }
        return 0;
    }
}
