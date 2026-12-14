package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectApplicationResponse;

public interface StartProspectApplicationUseCase {

    ProspectApplicationResponse start(StartProspectApplicationCommand command);
}
