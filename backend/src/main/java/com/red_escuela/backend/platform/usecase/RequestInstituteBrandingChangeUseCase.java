package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.RequestInstituteBrandingCommand;

public interface RequestInstituteBrandingChangeUseCase {

    Long requestInstituteBrandingChange(RequestInstituteBrandingCommand command);
}
