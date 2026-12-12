package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectTaskResponse;
import com.red_escuela.backend.enrollment.service.ProspectCrmReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListProspectTasksService implements ListProspectTasksUseCase {

    private final ProspectCrmReader prospectCrmReader;

    public ListProspectTasksService(ProspectCrmReader prospectCrmReader) {
        this.prospectCrmReader = prospectCrmReader;
    }

    @Override
    public PageResponse<ProspectTaskResponse> list(ListProspectActivityCommand command) {
        return prospectCrmReader.tasks(command.studentId(), command.page(), command.size());
    }
}
