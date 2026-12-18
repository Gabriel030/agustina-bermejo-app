package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ContactType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterProspectContactRequest(
        @NotNull ContactType type,
        @NotBlank @Size(max = 2000) String note) {
}
