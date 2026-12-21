package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasskeyRenameRequest(@NotBlank @Size(max = 60) String deviceName) {
}
