package com.red_escuela.backend.identity.dto;

public record PasskeyRegistrationOptionsCommand(Long personId, String currentPassword, String ipAddress) {
}
