package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.RequestInstituteAdminCommand;

public interface RequestInstituteAdminChangeUseCase {

    Long requestInstituteAdminChange(RequestInstituteAdminCommand command);
}
