package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.Size;

public record PasskeyRegistrationOptionsRequest(@Size(max = 255) String currentPassword) {
}
