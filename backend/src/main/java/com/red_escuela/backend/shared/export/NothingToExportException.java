package com.red_escuela.backend.shared.export;

import com.red_escuela.backend.shared.exception.ReportsErrorCode;
import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class NothingToExportException extends UnprocessableEntityException implements ReportsErrorCode {
    public NothingToExportException() {
        super("El listado no tiene resultados para exportar");
    }
}
