package com.red_escuela.backend.shared.export;

import com.red_escuela.backend.shared.exception.ReportsErrorCode;
import com.red_escuela.backend.shared.exception.ReportsErrorDetails;
import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

import java.util.Map;

public class ExportRowLimitExceededException extends UnprocessableEntityException implements ReportsErrorCode, ReportsErrorDetails {

    private final long maxRows;
    private final long totalRows;

    public ExportRowLimitExceededException(long maxRows, long totalRows) {
        super("El listado tiene " + totalRows + " filas y el máximo exportable es " + maxRows);
        this.maxRows = maxRows;
        this.totalRows = totalRows;
    }

    @Override
    public Map<String, Object> details() {
        return Map.of("maxRows", maxRows, "totalRows", totalRows);
    }
}
