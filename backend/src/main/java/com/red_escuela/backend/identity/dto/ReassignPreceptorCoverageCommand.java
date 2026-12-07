package com.red_escuela.backend.identity.dto;

import java.util.List;

public record ReassignPreceptorCoverageCommand(Long preceptorId, List<PreceptorCoverageTargetRequest> targets, Long actorId) {
}
