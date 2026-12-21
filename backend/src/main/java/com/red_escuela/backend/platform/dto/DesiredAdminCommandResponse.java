package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.AdminCommandType;
import com.red_escuela.backend.platform.domain.DesiredAdminCommand;

public record DesiredAdminCommandResponse(
        Long commandId, AdminCommandType type, String firstName, String lastName, String email, String documentType, String documentNumber) {

    public static DesiredAdminCommandResponse of(DesiredAdminCommand command) {
        return new DesiredAdminCommandResponse(
                command.commandId(), command.type(), command.firstName(), command.lastName(), command.email(),
                command.documentType(), command.documentNumber());
    }
}
