package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectTaskResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListMyProspectTasksUseCase {

    PageResponse<ProspectTaskResponse> list(ListMyProspectTasksCommand command);
}
