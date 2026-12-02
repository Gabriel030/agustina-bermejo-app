package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeStaffRoleRequest(
        @NotBlank @Size(max = 50) String role,
        @NotBlank @Size(max = 500) String reason) {
}
