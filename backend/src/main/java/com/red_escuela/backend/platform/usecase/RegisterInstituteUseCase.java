package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.RegisterInstituteCommand;
import com.red_escuela.backend.platform.domain.RegisteredInstitute;

public interface RegisterInstituteUseCase {

    RegisteredInstitute registerInstitute(RegisterInstituteCommand command);
}
