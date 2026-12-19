package com.red_escuela.backend.identity.dto;

public record MfaChallengeResponse(String challenge, boolean enrollmentRequired, long expiresIn) {
}
