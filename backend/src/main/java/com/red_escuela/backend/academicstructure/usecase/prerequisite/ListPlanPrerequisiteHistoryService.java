package com.red_escuela.backend.academicstructure.usecase.prerequisite;

import com.red_escuela.backend.academicstructure.dto.PrerequisiteHistoryEntryResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.academicstructure.service.PrerequisiteHistoryReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListPlanPrerequisiteHistoryService implements ListPlanPrerequisiteHistoryUseCase {

    private final PrerequisiteHistoryReader historyReader;

    public ListPlanPrerequisiteHistoryService(PrerequisiteHistoryReader historyReader) {
        this.historyReader = historyReader;
    }

    @Override
    public PageResponse<PrerequisiteHistoryEntryResponse> listPlanPrerequisiteHistory(ListPrerequisiteHistoryCommand command) {
        return historyReader.listByPlan(command.id(), command.page(), command.size());
    }
}
