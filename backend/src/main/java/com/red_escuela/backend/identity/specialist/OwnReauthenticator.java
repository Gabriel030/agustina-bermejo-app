package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.exception.GoogleReauthenticationFailedException;
import com.red_escuela.backend.identity.exception.InvalidGoogleTokenException;
import com.red_escuela.backend.identity.infrastructure.GoogleIdTokenService;
import org.springframework.stereotype.Service;

@Service
public class OwnReauthenticator {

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
    }
}
