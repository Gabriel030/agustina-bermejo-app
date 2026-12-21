package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteData;
import com.red_escuela.backend.platform.domain.UpdateInstituteCommand;

public interface UpdateInstituteUseCase {

    InstituteData updateInstitute(UpdateInstituteCommand command);
}
