package com.red_escuela.backend.identity.exception;

public class MfaChallengeRequiredException extends RuntimeException {
    private final String challenge;
    private final boolean enrollmentRequired;
    private final long expiresIn;

    public MfaChallengeRequiredException(String challenge, boolean enrollmentRequired, long expiresIn) {
        super("Se requiere segundo factor", null, false, false);
        this.challenge = challenge;
        this.enrollmentRequired = enrollmentRequired;
        this.expiresIn = expiresIn;
    }

    public String challenge() {
        return challenge;
    }

    public boolean enrollmentRequired() {
        return enrollmentRequired;
    }

    public long expiresIn() {
        return expiresIn;
    }
}
