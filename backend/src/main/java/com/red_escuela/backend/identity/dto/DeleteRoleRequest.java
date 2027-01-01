package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeleteRoleRequest(@NotBlank @Size(max = 500) String reason) {
}
