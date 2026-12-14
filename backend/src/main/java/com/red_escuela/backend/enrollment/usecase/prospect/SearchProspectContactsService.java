package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectContactListItemResponse;
import com.red_escuela.backend.enrollment.service.ProspectContactGridReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class SearchProspectContactsService implements SearchProspectContactsUseCase {

    private final ProspectContactGridReader gridReader;

    public SearchProspectContactsService(ProspectContactGridReader gridReader) {
        this.gridReader = gridReader;
    }

    @Override
    public PageResponse<ProspectContactListItemResponse> search(SearchProspectContactsCommand command) {
        return gridReader.list(command.filter(), command.sort(), command.page(), command.size());
    }
}
