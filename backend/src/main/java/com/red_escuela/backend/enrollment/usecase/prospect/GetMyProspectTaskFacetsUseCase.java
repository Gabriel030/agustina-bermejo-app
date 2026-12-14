package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.MyTaskGridFilter;
import com.red_escuela.backend.enrollment.dto.ProspectTaskFacetsResponse;

public interface GetMyProspectTaskFacetsUseCase {
    ProspectTaskFacetsResponse getMyTaskFacets(MyTaskGridFilter filter);
}
