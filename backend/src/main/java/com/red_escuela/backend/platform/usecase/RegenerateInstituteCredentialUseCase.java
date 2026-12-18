package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.RegenerateInstituteCredentialCommand;
import com.red_escuela.backend.platform.domain.RegeneratedInstituteCredential;

public interface RegenerateInstituteCredentialUseCase {

    RegeneratedInstituteCredential regenerateInstituteCredential(RegenerateInstituteCredentialCommand command);
}
