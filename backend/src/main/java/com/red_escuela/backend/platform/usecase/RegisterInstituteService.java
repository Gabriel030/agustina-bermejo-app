package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.RegisterInstituteCommand;
import com.red_escuela.backend.platform.domain.RegisteredInstitute;
import com.red_escuela.backend.platform.specialist.InstituteRegistrar;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RegisterInstituteService implements RegisterInstituteUseCase {

    private final InstituteRegistrar instituteRegistrar;

    public RegisterInstituteService(InstituteRegistrar instituteRegistrar) {
        this.instituteRegistrar = instituteRegistrar;
    }

    @Override
    public RegisteredInstitute registerInstitute(RegisterInstituteCommand command) {
        return instituteRegistrar.register(command);
    }
}
