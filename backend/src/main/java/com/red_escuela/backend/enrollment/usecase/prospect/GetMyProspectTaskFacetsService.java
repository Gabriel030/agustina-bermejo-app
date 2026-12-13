package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.MyTaskGridFilter;
import com.red_escuela.backend.enrollment.dto.ProspectTaskFacetsResponse;
import com.red_escuela.backend.enrollment.service.ProspectCrmReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetMyProspectTaskFacetsService implements GetMyProspectTaskFacetsUseCase {

    private final ProspectCrmReader prospectCrmReader;

    public GetMyProspectTaskFacetsService(ProspectCrmReader prospectCrmReader) {
        this.prospectCrmReader = prospectCrmReader;
    }

    @Override
    public ProspectTaskFacetsResponse getMyTaskFacets(MyTaskGridFilter filter) {
        return prospectCrmReader.myTaskFacets(filter);
    }
}
