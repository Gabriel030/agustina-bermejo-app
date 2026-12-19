package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.exception.GoogleReauthenticationExpiredException;
import com.red_escuela.backend.identity.exception.GoogleReauthenticationFailedException;
import com.red_escuela.backend.identity.exception.InvalidGoogleTokenException;
import com.red_escuela.backend.identity.infrastructure.GoogleIdTokenService;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class OwnReauthenticator {

    static final Duration MAX_TOKEN_AGE = Duration.ofMinutes(5);

    private final CurrentPasswordVerifier currentPasswordVerifier;
    private final GoogleIdTokenService googleIdTokenService;

    public OwnReauthenticator(CurrentPasswordVerifier currentPasswordVerifier, GoogleIdTokenService googleIdTokenService) {
        this.currentPasswordVerifier = currentPasswordVerifier;
        this.googleIdTokenService = googleIdTokenService;
    }

    public void requireReauthenticated(Person person, String currentPassword, String googleIdToken) {
        if (!person.reauthenticatesWithGoogle()) {
            currentPasswordVerifier.requireMatches(person, currentPassword);
            return;
        }
        if (googleIdToken == null || googleIdToken.isBlank()) {
            throw new GoogleReauthenticationFailedException();
        }
        GoogleIdTokenService.GoogleProfile profile;
        try {
            profile = googleIdTokenService.verify(googleIdToken);
        } catch (InvalidGoogleTokenException invalid) {
            throw new GoogleReauthenticationFailedException();
        }
        if (!person.getGoogleSubjectId().equals(profile.subject())) {
            throw new GoogleReauthenticationFailedException();
        }
        Instant issuedAt = profile.issuedAt();
        if (issuedAt == null || issuedAt.plus(MAX_TOKEN_AGE).isBefore(ApplicationTime.instant())) {
            throw new GoogleReauthenticationExpiredException();
        }
    }
}
