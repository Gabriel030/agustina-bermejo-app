package com.red_escuela.backend.identity.dto;

public record PasskeySettingsCommand(Long personId, boolean requireMfaCode, String currentPassword) {
}
