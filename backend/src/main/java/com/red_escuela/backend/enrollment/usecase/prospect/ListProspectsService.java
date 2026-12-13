package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectListItemResponse;
import com.red_escuela.backend.enrollment.service.ProspectGridReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;


@UseCase
public class ListProspectsService implements ListProspectsUseCase {

    private final ProspectGridReader prospectGridReader;

    public ListProspectsService(ProspectGridReader prospectGridReader) {
        this.prospectGridReader = prospectGridReader;
    }

    @Override
    public PageResponse<ProspectListItemResponse> list(ListProspectsCommand command) {
        return prospectGridReader.list(command.filter(), command.sort(), command.page(), command.size());
    }
}
