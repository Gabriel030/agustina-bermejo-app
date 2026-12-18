package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectTaskResponse;

public interface CompleteProspectTaskUseCase {

    ProspectTaskResponse complete(Long taskId);
}
