package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.ReportedAdmin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReportedAdminRequest(@NotBlank @Size(max = 255) String email, @NotBlank @Size(max = 300) String fullName, boolean active) {

    public ReportedAdmin toDomain() {
        return new ReportedAdmin(email, fullName, active);
    }
}
