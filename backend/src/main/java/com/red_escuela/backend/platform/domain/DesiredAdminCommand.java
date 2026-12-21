package com.red_escuela.backend.platform.domain;

public record DesiredAdminCommand(
        Long commandId,
        AdminCommandType type,
        String firstName,
        String lastName,
        String email,
        String documentType,
        String documentNumber) {
}
