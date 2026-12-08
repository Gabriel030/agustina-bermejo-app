package com.red_escuela.backend.identity.usecase.preceptorcoverage;

import com.red_escuela.backend.identity.dto.ListUncoveredPreceptorTargetsCommand;
import com.red_escuela.backend.identity.dto.UncoveredPreceptorTargetResponse;
import com.red_escuela.backend.identity.specialist.UncoveredPreceptorTargetReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListUncoveredPreceptorTargetsService implements ListUncoveredPreceptorTargetsUseCase {

    private final UncoveredPreceptorTargetReader uncoveredPreceptorTargetReader;

    public ListUncoveredPreceptorTargetsService(UncoveredPreceptorTargetReader uncoveredPreceptorTargetReader) {
        this.uncoveredPreceptorTargetReader = uncoveredPreceptorTargetReader;
    }

    @Override
    public PageResponse<UncoveredPreceptorTargetResponse> listUncoveredPreceptorTargets(ListUncoveredPreceptorTargetsCommand command) {
        return uncoveredPreceptorTargetReader.list(command);
    }
}
