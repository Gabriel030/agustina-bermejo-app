package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectGridFilter;
import com.red_escuela.backend.enrollment.dto.ProspectSort;

public record ListProspectsCommand(ProspectGridFilter filter, ProspectSort sort, int page, int size) {
}
