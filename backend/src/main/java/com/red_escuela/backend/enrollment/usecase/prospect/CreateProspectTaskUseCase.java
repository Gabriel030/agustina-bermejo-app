package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectTaskResponse;

public interface CreateProspectTaskUseCase {

    ProspectTaskResponse create(CreateProspectTaskCommand command);
}
