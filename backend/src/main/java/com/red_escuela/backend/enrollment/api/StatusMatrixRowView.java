package com.red_escuela.backend.enrollment.api;

import java.util.List;

public record StatusMatrixRowView(Long enrollmentId, Long studentId, String lastname, String name, String documentNumber,
                                  String cohortCode, Integer entryYear, List<MatrixCellState> cells, int approvedCount) {
}
