package com.red_escuela.backend.identity.events;

public record OrphanedPreceptorAssignment(Long assignmentId, Long personId, PreceptorTargetKind kind, Long targetId) {
}
