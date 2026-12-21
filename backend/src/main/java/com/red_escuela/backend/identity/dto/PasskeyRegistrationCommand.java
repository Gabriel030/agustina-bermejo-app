package com.red_escuela.backend.identity.dto;

import java.util.Map;

public record PasskeyRegistrationCommand(Long personId, String challengeId, Map<String, Object> credential, String deviceName,
                                         String userAgent) {
}
