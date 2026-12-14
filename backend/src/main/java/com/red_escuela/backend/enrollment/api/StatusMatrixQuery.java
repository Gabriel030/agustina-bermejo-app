package com.red_escuela.backend.enrollment.api;

public record StatusMatrixQuery(Long planId, boolean remainingSubjects, boolean pendingFinals, boolean retakes,
                                Long cellSubjectId, MatrixCellState cellState, String search, Long cohortId,
                                Integer entryYear, StatusMatrixSort sort) {

    public StatusMatrixQuery {
        sort = sort == null ? StatusMatrixSort.NAME : sort;
    }
}
