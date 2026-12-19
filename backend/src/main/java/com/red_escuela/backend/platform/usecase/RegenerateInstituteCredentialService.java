package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.RegenerateInstituteCredentialCommand;
import com.red_escuela.backend.platform.domain.RegeneratedInstituteCredential;
import com.red_escuela.backend.platform.specialist.InstituteCredentialRegenerator;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RegenerateInstituteCredentialService implements RegenerateInstituteCredentialUseCase {

    private final InstituteCredentialRegenerator credentialRegenerator;

    public RegenerateInstituteCredentialService(InstituteCredentialRegenerator credentialRegenerator) {
        this.credentialRegenerator = credentialRegenerator;
    }

    @Override
    public RegeneratedInstituteCredential regenerateInstituteCredential(RegenerateInstituteCredentialCommand command) {
        return credentialRegenerator.regenerate(command);
    }
}
