package com.red_escuela.backend.identity.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeStaffRoleRequest(
        @NotEmpty @Size(max = 10) List<@NotBlank @Size(max = 50) String> roles,
        @NotBlank @Size(max = 500) String reason) {
}
