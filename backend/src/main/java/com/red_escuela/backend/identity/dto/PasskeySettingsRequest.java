package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PasskeySettingsRequest(@NotNull Boolean requireMfaCode, @Size(max = 255) String currentPassword) {
}
