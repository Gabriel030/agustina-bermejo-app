package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.RequestInstituteBrandingCommand;
import com.red_escuela.backend.platform.specialist.InstituteBrandingCommandRequester;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RequestInstituteBrandingChangeService implements RequestInstituteBrandingChangeUseCase {

    private final InstituteBrandingCommandRequester commandRequester;

    public RequestInstituteBrandingChangeService(InstituteBrandingCommandRequester commandRequester) {
        this.commandRequester = commandRequester;
    }

    @Override
    public Long requestInstituteBrandingChange(RequestInstituteBrandingCommand command) {
        return commandRequester.request(command);
    }
}
