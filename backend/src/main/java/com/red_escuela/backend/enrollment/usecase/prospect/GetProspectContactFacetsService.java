package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectContactFacetsResponse;
import com.red_escuela.backend.enrollment.service.ProspectContactGridReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetProspectContactFacetsService implements GetProspectContactFacetsUseCase {

    private final ProspectContactGridReader gridReader;

    public GetProspectContactFacetsService(ProspectContactGridReader gridReader) {
        this.gridReader = gridReader;
    }

    @Override
    public ProspectContactFacetsResponse getProspectContactFacets(GetProspectContactFacetsCommand command) {
        return gridReader.facets(command.filter(), command.authorQuery(), command.limit());
    }
}
