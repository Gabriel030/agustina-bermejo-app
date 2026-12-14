package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectContactResponse;

public interface RegisterProspectContactUseCase {

    ProspectContactResponse register(RegisterProspectContactCommand command);
}
