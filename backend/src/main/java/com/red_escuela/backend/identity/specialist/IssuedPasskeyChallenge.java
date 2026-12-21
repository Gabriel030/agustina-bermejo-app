package com.red_escuela.backend.identity.specialist;

public record IssuedPasskeyChallenge(String challengeId, long expiresInSeconds) {
}
