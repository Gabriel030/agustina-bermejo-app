package com.red_escuela.backend.identity.dto;

import java.util.List;

public record MfaEnrollmentConfirmResponse(String accessToken, long expiresIn, List<String> recoveryCodes) {
}
