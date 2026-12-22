package com.red_escuela.backend.platform.domain;

public record RequestInstituteAdminCommand(
        Long instituteId,
        AdminCommandType type,
        String firstName,
        String lastName,
        String email,
        String documentType,
        String documentNumber) {
}
