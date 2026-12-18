package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectContactGridFilter;

public record GetProspectContactFacetsCommand(ProspectContactGridFilter filter, String authorQuery, Integer limit) {
}
