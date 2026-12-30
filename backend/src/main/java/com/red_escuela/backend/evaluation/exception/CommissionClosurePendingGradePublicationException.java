package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorCode;
import com.red_escuela.backend.shared.exception.ReportsErrorDetails;

import java.util.List;
import java.util.Map;

public class CommissionClosurePendingGradePublicationException extends ConflictException
        implements ReportsErrorCode, ReportsErrorDetails {

    private final List<Map<String, Object>> pendingEvaluations;

    public CommissionClosurePendingGradePublicationException(Long sectionId, List<Map<String, Object>> pendingEvaluations) {
        super("La comisión " + sectionId + " tiene evaluaciones pendientes de autorización: no se puede cerrar");
        this.pendingEvaluations = List.copyOf(pendingEvaluations);
    }

    @Override
    public Map<String, Object> details() {
        if (pendingEvaluations == null) {
            return Map.of();
        }
        return Map.of("pendingEvaluations", pendingEvaluations);
    }
}
