package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectContactFacetsResponse;

public interface GetProspectContactFacetsUseCase {

    ProspectContactFacetsResponse getProspectContactFacets(GetProspectContactFacetsCommand command);
}
