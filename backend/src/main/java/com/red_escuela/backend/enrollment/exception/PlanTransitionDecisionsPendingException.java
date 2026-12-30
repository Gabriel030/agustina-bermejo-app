package com.red_escuela.backend.enrollment.exception;

import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorDetails;
import java.util.Map;

public class PlanTransitionDecisionsPendingException extends ConflictException implements ReportsErrorDetails {
    private final long pendingCount;

    public PlanTransitionDecisionsPendingException(Long batchId, long pendingCount) {
        super("El lote de pase " + batchId + " tiene " + pendingCount + " alumnos sin decidir");
        this.pendingCount = pendingCount;
    }

    @Override
    public Map<String, Object> details() {
        return pendingCount == 0 ? Map.of() : Map.of("pendingCount", pendingCount);
    }
}
