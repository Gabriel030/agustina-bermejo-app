package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectTaskResponse;
import com.red_escuela.backend.enrollment.service.ProspectCrmReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListMyProspectTasksService implements ListMyProspectTasksUseCase {

    private final ProspectCrmReader prospectCrmReader;

    public ListMyProspectTasksService(ProspectCrmReader prospectCrmReader) {
        this.prospectCrmReader = prospectCrmReader;
    }

    @Override
    public PageResponse<ProspectTaskResponse> list(ListMyProspectTasksCommand command) {
        return prospectCrmReader.myTasks(command.filter(), command.sort(), command.page(), command.size());
    }
}
