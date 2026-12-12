package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectContactResponse;
import com.red_escuela.backend.enrollment.service.ProspectCrmReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListProspectContactsService implements ListProspectContactsUseCase {

    private final ProspectCrmReader prospectCrmReader;

    public ListProspectContactsService(ProspectCrmReader prospectCrmReader) {
        this.prospectCrmReader = prospectCrmReader;
    }

    @Override
    public PageResponse<ProspectContactResponse> list(ListProspectActivityCommand command) {
        return prospectCrmReader.contacts(command.studentId(), command.page(), command.size());
    }
}
