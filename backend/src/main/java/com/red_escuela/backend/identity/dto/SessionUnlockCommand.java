package com.red_escuela.backend.identity.dto;

import java.util.Map;

public record SessionUnlockCommand(String refreshToken, String password, String idToken, String challengeId,
                                   Map<String, Object> credential, String ipAddress) {
}
