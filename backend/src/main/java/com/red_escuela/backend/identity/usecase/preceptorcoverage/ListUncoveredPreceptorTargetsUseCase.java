package com.red_escuela.backend.identity.usecase.preceptorcoverage;

import com.red_escuela.backend.identity.dto.ListUncoveredPreceptorTargetsCommand;
import com.red_escuela.backend.identity.dto.UncoveredPreceptorTargetResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListUncoveredPreceptorTargetsUseCase {
    PageResponse<UncoveredPreceptorTargetResponse> listUncoveredPreceptorTargets(ListUncoveredPreceptorTargetsCommand command);
}
