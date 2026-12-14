package com.red_escuela.backend.reports.usecase.statusmatrix;

import com.red_escuela.backend.enrollment.api.MatrixCellState;
import com.red_escuela.backend.enrollment.api.StatusMatrixQuery;
import com.red_escuela.backend.enrollment.api.StatusMatrixSort;

import java.util.Locale;

public record StatusMatrixFilter(Long planId, boolean remainingSubjects, boolean pendingFinals, boolean retakes,
                                 String cell, String search, Long cohortId, Integer entryYear, String sort) {

    public StatusMatrixQuery toQuery() {
        Long cellSubjectId = null;
        MatrixCellState cellState = null;
        if (cell != null && !cell.isBlank()) {
            String[] parts = cell.split(":");
            if (parts.length != 2) {
                throw new IllegalArgumentException("Filtro de celda inválido: " + cell);
            }
            cellSubjectId = Long.valueOf(parts[0].trim());
            cellState = MatrixCellState.valueOf(parts[1].trim().toUpperCase(Locale.ROOT));
        }
        StatusMatrixSort order = sort == null || sort.isBlank() ? null : StatusMatrixSort.valueOf(sort.trim().toUpperCase(Locale.ROOT));
        return new StatusMatrixQuery(planId, remainingSubjects, pendingFinals, retakes, cellSubjectId, cellState, search,
                cohortId, entryYear, order);
    }
}
