package com.red_escuela.backend.reports.specialist;

import com.red_escuela.backend.enrollment.api.MatrixCellState;
import com.red_escuela.backend.enrollment.api.StatusMatrixRowView;
import com.red_escuela.backend.reports.dto.StatusMatrixResponse;

import java.util.ArrayList;
import java.util.List;

public final class StatusMatrixRows {

    private StatusMatrixRows() {
    }

    public static StatusMatrixResponse.Row responseRowOf(StatusMatrixRowView row) {
        return new StatusMatrixResponse.Row(row.enrollmentId(), row.studentId(), row.lastname(), row.name(),
                row.documentNumber(), row.cohortCode(), row.entryYear(),
                row.cells().stream().map(MatrixCellState::name).toList(), row.approvedCount());
    }

    public static String labelOf(MatrixCellState state) {
        return switch (state) {
            case APPROVED -> "Aprobada";
            case REQUIRES_FINAL -> "Final pendiente";
            case RETAKE -> "Recursa";
            case IN_PROGRESS -> "En curso";
            case APPROVAL_PENDING -> "Aprobación pendiente";
            case NOT_TAKEN -> "Sin cursar";
        };
    }

    public static List<String> exportRowOf(StatusMatrixRowView row, boolean includePersonalData) {
        List<String> values = new ArrayList<>();
        values.add(row.lastname() + ", " + row.name());
        if (includePersonalData) {
            values.add(row.documentNumber() == null ? "" : row.documentNumber());
        }
        values.add(row.cohortCode() == null ? "" : row.cohortCode());
        values.add(row.entryYear() == null ? "" : String.valueOf(row.entryYear()));
        row.cells().forEach(state -> values.add(labelOf(state)));
        values.add(String.valueOf(row.approvedCount()));
        return values;
    }
}
