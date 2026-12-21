package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.AdminCommandType;
import com.red_escuela.backend.platform.domain.RequestInstituteAdminCommand;
import com.red_escuela.backend.shared.domain.DocumentType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateInstituteAdminRequest(
        @NotBlank @Size(max = 255) String firstName,
        @NotBlank @Size(max = 255) String lastName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotNull DocumentType documentType,
        @NotBlank @Size(max = 50) String documentNumber) {

    public RequestInstituteAdminCommand toCommand(Long instituteId) {
        return new RequestInstituteAdminCommand(
                instituteId, AdminCommandType.CREATE, firstName, lastName, email, documentType.name(), documentNumber);
    }
}
