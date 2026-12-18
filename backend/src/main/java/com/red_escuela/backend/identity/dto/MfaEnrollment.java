package com.red_escuela.backend.identity.dto;

import java.util.List;

public record MfaEnrollment(AuthTokens tokens, List<String> recoveryCodes) {
}
