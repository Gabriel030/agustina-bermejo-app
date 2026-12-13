package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectGridFilter;

public record GetProspectFacetsCommand(ProspectGridFilter filter, String assigneeQuery, Integer limit) {
}
