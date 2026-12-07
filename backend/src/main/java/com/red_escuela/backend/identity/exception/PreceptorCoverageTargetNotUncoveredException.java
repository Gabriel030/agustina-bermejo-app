package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ReportsErrorDetails;

import java.util.Map;

public class PreceptorCoverageTargetNotUncoveredException extends ConflictException implements ReportsErrorDetails {
    private final PreceptorTargetKind kind;
    private final Long targetId;

    public PreceptorCoverageTargetNotUncoveredException(PreceptorTargetKind kind, Long targetId) {
        super("El destino " + kind + " " + targetId + " no está sin preceptor activo");
        this.kind = kind;
        this.targetId = targetId;
    }

    @Override
    public Map<String, Object> details() {
        if (kind == null || targetId == null) {
            return Map.of();
        }
        return Map.of("kind", kind.name(), "targetId", targetId);
    }
}
