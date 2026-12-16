package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectFacetsResponse;

public interface GetProspectFacetsUseCase {
    ProspectFacetsResponse getProspectFacets(GetProspectFacetsCommand command);
}
