package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record PasskeyLoginVerifyRequest(@NotBlank @Size(max = 200) String challengeId, @NotNull Map<String, Object> credential) {
}
