package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectFacetsResponse;
import com.red_escuela.backend.enrollment.service.ProspectGridReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetProspectFacetsService implements GetProspectFacetsUseCase {

    private final ProspectGridReader prospectGridReader;

    public GetProspectFacetsService(ProspectGridReader prospectGridReader) {
        this.prospectGridReader = prospectGridReader;
    }

    @Override
    public ProspectFacetsResponse getProspectFacets(GetProspectFacetsCommand command) {
        return prospectGridReader.facets(command.filter(), command.assigneeQuery(), command.limit());
    }
}
