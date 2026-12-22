package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RevokePasskeysRequest(@NotBlank @Size(min = 5, max = 200) String reason) {
}
