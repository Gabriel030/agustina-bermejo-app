package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectListFilter;

public record ListProspectsCommand(String search, ProspectListFilter filter, int page, int size) {
}
