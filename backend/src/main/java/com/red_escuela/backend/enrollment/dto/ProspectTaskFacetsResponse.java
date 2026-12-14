package com.red_escuela.backend.enrollment.dto;

import java.util.List;

public record ProspectTaskFacetsResponse(long total, List<DueFacet> due) {

    public record DueFacet(MyProspectTaskFilter value, long count) {
    }
}
