package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.BrandingImageKind;
import com.red_escuela.backend.platform.domain.BrandingCommandAction;
import com.red_escuela.backend.platform.domain.DesiredBrandingCommand;

public record DesiredBrandingCommandResponse(Long commandId, BrandingImageKind kind, BrandingCommandAction action, String contentType, byte[] content) {

    public static DesiredBrandingCommandResponse of(DesiredBrandingCommand command) {
        return new DesiredBrandingCommandResponse(command.commandId(), command.kind(), command.action(), command.contentType(), command.content());
    }
}
