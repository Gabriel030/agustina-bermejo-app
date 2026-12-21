package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.RequestInstituteAdminCommand;
import com.red_escuela.backend.platform.specialist.InstituteAdminCommandRequester;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RequestInstituteAdminChangeService implements RequestInstituteAdminChangeUseCase {

    private final InstituteAdminCommandRequester commandRequester;

    public RequestInstituteAdminChangeService(InstituteAdminCommandRequester commandRequester) {
        this.commandRequester = commandRequester;
    }

    @Override
    public Long requestInstituteAdminChange(RequestInstituteAdminCommand command) {
        return commandRequester.request(command);
    }
}
