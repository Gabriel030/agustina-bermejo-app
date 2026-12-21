package com.red_escuela.backend.identity.dto;

import java.util.Map;

public record PasskeyRegistrationOptionsResponse(String challengeId, Map<String, Object> publicKey) {
}
